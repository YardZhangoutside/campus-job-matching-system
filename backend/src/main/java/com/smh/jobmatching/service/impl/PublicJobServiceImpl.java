package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.JobSkill;
import com.smh.jobmatching.entity.JobViewHistory;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.JobSkillMapper;
import com.smh.jobmatching.mapper.JobViewHistoryMapper;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.service.PublicJobService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.vo.CompanyInfoVO;
import com.smh.jobmatching.vo.JobDetailVO;
import com.smh.jobmatching.vo.JobSkillVO;
import com.smh.jobmatching.vo.JobSummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 公开岗位搜索、筛选和详情查询服务。
 */
@Service
public class PublicJobServiceImpl implements PublicJobService {

    private static final String STATUS_ONLINE = "ONLINE";

    private final JobPostMapper jobPostMapper;
    private final JobSkillMapper jobSkillMapper;
    private final SkillTagMapper skillTagMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final JobViewHistoryMapper jobViewHistoryMapper;
    private final RedisCacheService cacheService;

    public PublicJobServiceImpl(
            JobPostMapper jobPostMapper,
            JobSkillMapper jobSkillMapper,
            SkillTagMapper skillTagMapper,
            CompanyProfileMapper companyProfileMapper,
            JobViewHistoryMapper jobViewHistoryMapper,
            RedisCacheService cacheService
    ) {
        this.jobPostMapper = jobPostMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillTagMapper = skillTagMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.jobViewHistoryMapper = jobViewHistoryMapper;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<JobSummaryVO> listJobs(
            long current,
            long size,
            String keyword,
            String category,
            String city,
            String educationReq,
            Integer salaryMin,
            Integer salaryMax,
            Long skillId,
            String sort
    ) {
        List<Long> skillMatchedJobIds = null;
        if (skillId != null) {
            skillMatchedJobIds = jobSkillMapper.selectList(
                            Wrappers.<JobSkill>lambdaQuery()
                                    .eq(JobSkill::getSkillId, skillId)
                    )
                    .stream()
                    .map(JobSkill::getJobId)
                    .distinct()
                    .toList();
            if (skillMatchedJobIds.isEmpty()) {
                return PageResult.of(current, size, 0, 0, List.of());
            }
        }

        String normalizedKeyword = normalizeText(keyword);
        String normalizedCategory = normalizeText(category);
        String normalizedCity = normalizeText(city);
        String normalizedEducation = normalizeText(educationReq);
        LocalDateTime now = LocalDateTime.now();
        Page<JobPost> page = Page.of(current, size);

        var query = Wrappers.<JobPost>lambdaQuery()
                .eq(JobPost::getStatus, STATUS_ONLINE)
                .and(
                        wrapper -> wrapper
                                .isNull(JobPost::getExpiredAt)
                                .or()
                                .gt(JobPost::getExpiredAt, now)
                )
                .eq(
                        normalizedCategory != null,
                        JobPost::getCategory,
                        normalizedCategory
                )
                .eq(normalizedCity != null, JobPost::getCity, normalizedCity)
                .eq(
                        normalizedEducation != null,
                        JobPost::getEducationReq,
                        normalizedEducation
                )
                .ge(salaryMin != null, JobPost::getSalaryMax, salaryMin)
                .le(salaryMax != null, JobPost::getSalaryMin, salaryMax)
                .in(
                        skillMatchedJobIds != null,
                        JobPost::getId,
                        skillMatchedJobIds == null ? List.of() : skillMatchedJobIds
                )
                .and(
                        normalizedKeyword != null,
                        wrapper -> wrapper
                                .like(JobPost::getTitle, normalizedKeyword)
                                .or()
                                .like(JobPost::getCategory, normalizedKeyword)
                                .or()
                                .like(JobPost::getDescription, normalizedKeyword)
                                .or()
                                .like(JobPost::getRequirement, normalizedKeyword)
                );

        applySort(query, sort);
        Page<JobPost> result = jobPostMapper.selectPage(page, query);
        List<JobSummaryVO> records = toSummaryList(result.getRecords());
        return PageResult.of(
                result.getCurrent(),
                result.getSize(),
                result.getTotal(),
                result.getPages(),
                records
        );
    }

    @Override
    @Transactional
    public JobDetailVO getJobDetail(Long jobId, Long studentId) {
        String cacheKey = "job:detail:" + jobId;
        JobDetailVO detail = cacheService.get(cacheKey, JobDetailVO.class);
        if (detail != null && isAvailable(detail.getJob())) {
            recordView(jobId, studentId, detail);
            return detail;
        }
        if (detail != null) {
            cacheService.delete(cacheKey);
        }

        JobPost jobPost = jobPostMapper.selectById(jobId);
        if (jobPost == null || !isAvailable(jobPost)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在或已下线");
        }

        CompanyProfile company = companyProfileMapper.selectById(jobPost.getCompanyId());
        CompanyInfoVO companyInfo = company == null
                ? null
                : toCompanyInfo(company);
        detail = new JobDetailVO(
                jobPost,
                companyInfo,
                getJobSkills(jobId)
        );
        recordView(jobId, studentId, detail);
        return detail;
    }

    private boolean isAvailable(JobPost jobPost) {
        return jobPost != null
                && STATUS_ONLINE.equals(jobPost.getStatus())
                && (
                jobPost.getExpiredAt() == null
                        || jobPost.getExpiredAt().isAfter(LocalDateTime.now())
        );
    }

    private void recordView(Long jobId, Long studentId, JobDetailVO detail) {
        int currentViewCount = detail.getJob().getViewCount() == null
                ? 0
                : detail.getJob().getViewCount();
        detail.getJob().setViewCount(currentViewCount + 1);
        jobPostMapper.update(
                null,
                Wrappers.<JobPost>lambdaUpdate()
                        .eq(JobPost::getId, jobId)
                        .setSql("view_count = view_count + 1")
        );

        if (studentId != null) {
            JobViewHistory history = new JobViewHistory();
            history.setStudentId(studentId);
            history.setJobId(jobId);
            history.setSource("DIRECT");
            history.setViewDurationSeconds(0);
            jobViewHistoryMapper.insert(history);
            cacheService.deleteByPattern("recommendation:" + studentId + ":*");
        }
        cacheService.set(
                "job:detail:" + jobId,
                detail,
                Duration.ofMinutes(5)
        );
    }

    private void applySort(
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobPost> query,
            String sort
    ) {
        String normalizedSort = normalizeText(sort);
        if ("salary".equalsIgnoreCase(normalizedSort)) {
            query.orderByDesc(JobPost::getSalaryMax)
                    .orderByDesc(JobPost::getId);
        } else if ("popular".equalsIgnoreCase(normalizedSort)) {
            query.orderByDesc(JobPost::getViewCount)
                    .orderByDesc(JobPost::getId);
        } else {
            query.orderByDesc(JobPost::getPublishedAt)
                    .orderByDesc(JobPost::getId);
        }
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

        Map<Long, List<JobSkillVO>> jobSkillMap = getJobSkillMap(jobs);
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
                            jobSkillMap.getOrDefault(job.getId(), List.of())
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

    private List<JobSkillVO> getJobSkills(Long jobId) {
        List<JobSkill> jobSkills = jobSkillMapper.selectList(
                Wrappers.<JobSkill>lambdaQuery().eq(JobSkill::getJobId, jobId)
        );
        if (jobSkills.isEmpty()) {
            return List.of();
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
                .map(item -> {
                    SkillTag tag = tagMap.get(item.getSkillId());
                    return new JobSkillVO(
                            tag.getId(),
                            tag.getSkillName(),
                            tag.getCategory(),
                            item.getRequiredLevel(),
                            item.getWeight()
                    );
                })
                .toList();
    }

    private CompanyInfoVO toCompanyInfo(CompanyProfile company) {
        return new CompanyInfoVO(
                company.getId(),
                company.getCompanyName(),
                company.getCompanyShortName(),
                company.getIndustry(),
                company.getCompanySize(),
                company.getCity(),
                company.getAddress(),
                company.getWebsite(),
                company.getDescription()
        );
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
