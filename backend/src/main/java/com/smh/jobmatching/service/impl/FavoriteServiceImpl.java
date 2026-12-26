package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobFavorite;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.JobSkill;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobFavoriteMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.JobSkillMapper;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.service.FavoriteService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.vo.JobSkillVO;
import com.smh.jobmatching.vo.JobSummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学生岗位收藏服务。
 */
@Service
public class FavoriteServiceImpl implements FavoriteService {

    private static final String STATUS_ONLINE = "ONLINE";

    private final JobFavoriteMapper jobFavoriteMapper;
    private final JobPostMapper jobPostMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final JobSkillMapper jobSkillMapper;
    private final SkillTagMapper skillTagMapper;
    private final RedisCacheService cacheService;

    public FavoriteServiceImpl(
            JobFavoriteMapper jobFavoriteMapper,
            JobPostMapper jobPostMapper,
            CompanyProfileMapper companyProfileMapper,
            JobSkillMapper jobSkillMapper,
            SkillTagMapper skillTagMapper,
            RedisCacheService cacheService
    ) {
        this.jobFavoriteMapper = jobFavoriteMapper;
        this.jobPostMapper = jobPostMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillTagMapper = skillTagMapper;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional
    public boolean addFavorite(Long studentId, Long jobId) {
        JobPost job = requireAvailableJob(jobId);
        boolean exists = isFavorite(studentId, jobId);
        if (exists) {
            return true;
        }

        JobFavorite favorite = new JobFavorite();
        favorite.setStudentId(studentId);
        favorite.setJobId(job.getId());
        jobFavoriteMapper.insert(favorite);
        jobPostMapper.update(
                null,
                Wrappers.<JobPost>lambdaUpdate()
                        .eq(JobPost::getId, jobId)
                        .setSql("favorite_count = favorite_count + 1")
        );
        cacheService.deleteByPattern("recommendation:" + studentId + ":*");
        cacheService.delete("job:detail:" + jobId);
        cacheService.delete("statistics:overview");
        return true;
    }

    @Override
    @Transactional
    public void removeFavorite(Long studentId, Long jobId) {
        int deleted = jobFavoriteMapper.delete(
                Wrappers.<JobFavorite>lambdaQuery()
                        .eq(JobFavorite::getStudentId, studentId)
                        .eq(JobFavorite::getJobId, jobId)
        );
        if (deleted > 0) {
            jobPostMapper.update(
                    null,
                    Wrappers.<JobPost>lambdaUpdate()
                            .eq(JobPost::getId, jobId)
                            .setSql(
                                    "favorite_count = GREATEST(favorite_count - 1, 0)"
                            )
            );
            cacheService.deleteByPattern("recommendation:" + studentId + ":*");
            cacheService.delete("job:detail:" + jobId);
            cacheService.delete("statistics:overview");
        }
    }

    @Override
    public boolean isFavorite(Long studentId, Long jobId) {
        return jobFavoriteMapper.exists(
                Wrappers.<JobFavorite>lambdaQuery()
                        .eq(JobFavorite::getStudentId, studentId)
                        .eq(JobFavorite::getJobId, jobId)
        );
    }

    @Override
    public PageResult<JobSummaryVO> listFavorites(
            Long studentId,
            long current,
            long size
    ) {
        Page<JobFavorite> page = Page.of(current, size);
        Page<JobFavorite> result = jobFavoriteMapper.selectPage(
                page,
                Wrappers.<JobFavorite>lambdaQuery()
                        .eq(JobFavorite::getStudentId, studentId)
                        .orderByDesc(JobFavorite::getCreatedAt)
                        .orderByDesc(JobFavorite::getId)
        );
        List<Long> jobIds = result.getRecords()
                .stream()
                .map(JobFavorite::getJobId)
                .toList();
        if (jobIds.isEmpty()) {
            return PageResult.of(
                    result.getCurrent(),
                    result.getSize(),
                    result.getTotal(),
                    result.getPages(),
                    List.of()
            );
        }

        LocalDateTime now = LocalDateTime.now();
        Map<Long, JobPost> jobMap = jobPostMapper.selectBatchIds(jobIds)
                .stream()
                .filter(
                        job -> STATUS_ONLINE.equals(job.getStatus())
                                && (
                                job.getExpiredAt() == null
                                        || job.getExpiredAt().isAfter(now)
                        )
                )
                .collect(Collectors.toMap(JobPost::getId, Function.identity()));
        List<JobPost> orderedJobs = jobIds.stream()
                .map(jobMap::get)
                .filter(job -> job != null)
                .toList();
        List<JobSummaryVO> summaries = toSummaryList(orderedJobs);

        return PageResult.of(
                result.getCurrent(),
                result.getSize(),
                result.getTotal(),
                result.getPages(),
                summaries
        );
    }

    private JobPost requireAvailableJob(Long jobId) {
        JobPost job = jobPostMapper.selectById(jobId);
        if (job == null || !STATUS_ONLINE.equals(job.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在或已下线");
        }
        if (
                job.getExpiredAt() != null
                        && !job.getExpiredAt().isAfter(LocalDateTime.now())
        ) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位已过期");
        }
        return job;
    }

    private List<JobSummaryVO> toSummaryList(List<JobPost> jobs) {
        if (jobs.isEmpty()) {
            return List.of();
        }
        List<Long> companyIds = jobs.stream()
                .map(JobPost::getCompanyId)
                .distinct()
                .toList();
        Map<Long, CompanyProfile> companyMap = companyProfileMapper
                .selectBatchIds(companyIds)
                .stream()
                .collect(Collectors.toMap(CompanyProfile::getId, Function.identity()));
        Map<Long, List<JobSkillVO>> skillMap = getJobSkillMap(jobs);

        return jobs.stream()
                .map(job -> {
                    CompanyProfile company = companyMap.get(job.getCompanyId());
                    return new JobSummaryVO(
                            job.getId(),
                            job.getCompanyId(),
                            company == null ? null : company.getCompanyName(),
                            company == null ? null : company.getCompanyShortName(),
                            job.getTitle(),
                            job.getCategory(),
                            job.getCity(),
                            job.getDistrict(),
                            job.getSalaryMin(),
                            job.getSalaryMax(),
                            job.getSalaryMonths(),
                            job.getEducationReq(),
                            job.getExperienceMin(),
                            job.getExperienceMax(),
                            job.getHeadcount(),
                            job.getPublishedAt(),
                            job.getViewCount(),
                            skillMap.getOrDefault(job.getId(), Collections.emptyList())
                    );
                })
                .toList();
    }

    private Map<Long, List<JobSkillVO>> getJobSkillMap(List<JobPost> jobs) {
        List<Long> jobIds = jobs.stream().map(JobPost::getId).toList();
        List<JobSkill> jobSkills = jobSkillMapper.selectList(
                Wrappers.<JobSkill>lambdaQuery().in(JobSkill::getJobId, jobIds)
        );
        if (jobSkills.isEmpty()) {
            return Map.of();
        }
        List<Long> skillIds = jobSkills.stream()
                .map(JobSkill::getSkillId)
                .distinct()
                .toList();
        Map<Long, SkillTag> tagMap = skillTagMapper.selectBatchIds(skillIds)
                .stream()
                .collect(Collectors.toMap(SkillTag::getId, Function.identity()));
        return jobSkills.stream()
                .filter(item -> tagMap.containsKey(item.getSkillId()))
                .collect(
                        Collectors.groupingBy(
                                JobSkill::getJobId,
                                Collectors.mapping(item -> {
                                    SkillTag tag = tagMap.get(item.getSkillId());
                                    return new JobSkillVO(
                                            tag.getId(),
                                            tag.getSkillName(),
                                            tag.getCategory(),
                                            item.getRequiredLevel(),
                                            item.getWeight()
                                    );
                                }, Collectors.toList())
                        )
                );
    }
}
