package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobApplication;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.JobSkill;
import com.smh.jobmatching.entity.Resume;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.entity.SysRole;
import com.smh.jobmatching.entity.SysUserRole;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobApplicationMapper;
import com.smh.jobmatching.mapper.JobFavoriteMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.JobSkillMapper;
import com.smh.jobmatching.mapper.ResumeMapper;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.mapper.SysRoleMapper;
import com.smh.jobmatching.mapper.SysUserMapper;
import com.smh.jobmatching.mapper.SysUserRoleMapper;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.service.StatisticsService;
import com.smh.jobmatching.vo.AdminStatisticsVO;
import com.smh.jobmatching.vo.NameValueVO;
import com.smh.jobmatching.vo.TrendPointVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理员首页统计服务。
 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MM-dd");

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final JobPostMapper jobPostMapper;
    private final ResumeMapper resumeMapper;
    private final JobApplicationMapper applicationMapper;
    private final JobFavoriteMapper favoriteMapper;
    private final JobSkillMapper jobSkillMapper;
    private final SkillTagMapper skillTagMapper;
    private final RedisCacheService cacheService;

    public StatisticsServiceImpl(
            SysUserMapper userMapper,
            SysRoleMapper roleMapper,
            SysUserRoleMapper userRoleMapper,
            CompanyProfileMapper companyProfileMapper,
            JobPostMapper jobPostMapper,
            ResumeMapper resumeMapper,
            JobApplicationMapper applicationMapper,
            JobFavoriteMapper favoriteMapper,
            JobSkillMapper jobSkillMapper,
            SkillTagMapper skillTagMapper,
            RedisCacheService cacheService
    ) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.jobPostMapper = jobPostMapper;
        this.resumeMapper = resumeMapper;
        this.applicationMapper = applicationMapper;
        this.favoriteMapper = favoriteMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillTagMapper = skillTagMapper;
        this.cacheService = cacheService;
    }

    @Override
    public AdminStatisticsVO getOverview() {
        String cacheKey = "statistics:overview";
        AdminStatisticsVO cached = cacheService.get(
                cacheKey,
                AdminStatisticsVO.class
        );
        if (cached != null) {
            return cached;
        }
        AdminStatisticsVO result = computeOverview();
        cacheService.set(cacheKey, result, Duration.ofSeconds(45));
        return result;
    }

    private AdminStatisticsVO computeOverview() {
        List<CompanyProfile> companies = companyProfileMapper.selectList(null);
        List<JobPost> jobs = jobPostMapper.selectList(null);
        List<JobApplication> applications = applicationMapper.selectList(null);
        List<JobPost> onlineJobs = jobs.stream()
                .filter(job -> "ONLINE".equals(job.getStatus()))
                .toList();

        Set<Long> activeUserIds = userMapper.selectList(null)
                .stream()
                .map(item -> item.getId())
                .collect(Collectors.toSet());
        Map<String, Long> roleIdMap = roleMapper.selectList(null)
                .stream()
                .collect(Collectors.toMap(SysRole::getRoleCode, SysRole::getId));
        List<SysUserRole> userRoles = userRoleMapper.selectList(null)
                .stream()
                .filter(item -> activeUserIds.contains(item.getUserId()))
                .toList();
        long studentCount = countRole(
                userRoles,
                roleIdMap.getOrDefault("STUDENT", -1L),
                activeUserIds
        );
        long enterpriseCount = countRole(
                userRoles,
                roleIdMap.getOrDefault("ENTERPRISE", -1L),
                activeUserIds
        );

        List<NameValueVO> applicationStatus = groupApplicationsByStatus(applications);
        List<NameValueVO> jobsByCategory = groupNameValues(
                onlineJobs.stream().map(JobPost::getCategory).toList()
        );
        List<NameValueVO> jobsByCity = groupNameValues(
                onlineJobs.stream().map(JobPost::getCity).toList()
        );
        List<NameValueVO> topSkills = topSkillDemand(onlineJobs);
        List<TrendPointVO> applicationTrend = applicationTrend(applications);

        return new AdminStatisticsVO(
                activeUserIds.size(),
                studentCount,
                enterpriseCount,
                companies.size(),
                companies.stream()
                        .filter(item -> "PENDING".equals(item.getAuditStatus()))
                        .count(),
                jobs.size(),
                onlineJobs.size(),
                jobs.stream().filter(item -> "PENDING".equals(item.getStatus())).count(),
                resumeMapper.selectCount(null),
                favoriteMapper.selectCount(null),
                applications.size(),
                applicationStatus,
                jobsByCategory,
                jobsByCity,
                topSkills,
                applicationTrend
        );
    }

    private long countRole(
            List<SysUserRole> roles,
            Long roleId,
            Set<Long> activeUserIds
    ) {
        Set<Long> userIds = roles.stream()
                .filter(item -> roleId.equals(item.getRoleId()))
                .map(SysUserRole::getUserId)
                .filter(activeUserIds::contains)
                .collect(Collectors.toSet());
        return userIds.size();
    }

    private List<NameValueVO> groupApplicationsByStatus(
            List<JobApplication> applications
    ) {
        Map<String, Long> result = new LinkedHashMap<>();
        List<String> order = List.of(
                "SUBMITTED",
                "VIEWED",
                "SCREENING",
                "INTERVIEW",
                "OFFER",
                "REJECTED",
                "WITHDRAWN"
        );
        Map<String, Long> counts = applications.stream()
                .collect(
                        Collectors.groupingBy(
                                JobApplication::getStatus,
                                Collectors.counting()
                        )
                );
        order.forEach(status -> result.put(status, counts.getOrDefault(status, 0L)));
        return result.entrySet()
                .stream()
                .map(entry -> new NameValueVO(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<NameValueVO> groupNameValues(List<String> values) {
        Map<String, Long> counts = values.stream()
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return counts.entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> new NameValueVO(entry.getKey(), entry.getValue()))
                .limit(10)
                .toList();
    }

    private List<NameValueVO> topSkillDemand(List<JobPost> onlineJobs) {
        Set<Long> onlineJobIds = onlineJobs.stream()
                .map(JobPost::getId)
                .collect(Collectors.toSet());
        if (onlineJobIds.isEmpty()) {
            return List.of();
        }
        List<JobSkill> jobSkills = jobSkillMapper.selectList(
                Wrappers.<JobSkill>lambdaQuery()
                        .in(JobSkill::getJobId, onlineJobIds)
        );
        Map<Long, Long> skillCounts = jobSkills.stream()
                .collect(Collectors.groupingBy(JobSkill::getSkillId, Collectors.counting()));
        if (skillCounts.isEmpty()) {
            return List.of();
        }
        Map<Long, SkillTag> tagMap = skillTagMapper.selectBatchIds(skillCounts.keySet())
                .stream()
                .collect(Collectors.toMap(SkillTag::getId, Function.identity()));
        return skillCounts.entrySet()
                .stream()
                .filter(entry -> tagMap.containsKey(entry.getKey()))
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(10)
                .map(entry -> new NameValueVO(
                        tagMap.get(entry.getKey()).getSkillName(),
                        entry.getValue()
                ))
                .toList();
    }

    private List<TrendPointVO> applicationTrend(
            List<JobApplication> applications
    ) {
        LocalDate today = LocalDate.now();
        Map<LocalDate, Long> counts = applications.stream()
                .filter(item -> item.getSubmittedAt() != null)
                .collect(
                        Collectors.groupingBy(
                                item -> item.getSubmittedAt().toLocalDate(),
                                Collectors.counting()
                        )
                );
        List<TrendPointVO> points = new ArrayList<>();
        for (int offset = 13; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            points.add(
                    new TrendPointVO(
                            date.format(DATE_FORMAT),
                            counts.getOrDefault(date, 0L)
                    )
            );
        }
        return points;
    }
}
