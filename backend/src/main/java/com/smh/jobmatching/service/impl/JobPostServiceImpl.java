package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.JobPostRequest;
import com.smh.jobmatching.dto.JobSkillRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.JobSkill;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.JobSkillMapper;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.service.JobPostService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.vo.JobPostVO;
import com.smh.jobmatching.vo.JobSkillVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 企业岗位发布、修改与查询服务。
 */
@Service
public class JobPostServiceImpl implements JobPostService {

    private static final String STATUS_PENDING = "PENDING";

    private final CompanyProfileMapper companyProfileMapper;
    private final JobPostMapper jobPostMapper;
    private final JobSkillMapper jobSkillMapper;
    private final SkillTagMapper skillTagMapper;
    private final RedisCacheService cacheService;

    public JobPostServiceImpl(
            CompanyProfileMapper companyProfileMapper,
            JobPostMapper jobPostMapper,
            JobSkillMapper jobSkillMapper,
            SkillTagMapper skillTagMapper,
            RedisCacheService cacheService
    ) {
        this.companyProfileMapper = companyProfileMapper;
        this.jobPostMapper = jobPostMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillTagMapper = skillTagMapper;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional
    public JobPostVO createJob(Long companyUserId, JobPostRequest request) {
        CompanyProfile company = requireCompanyProfile(companyUserId);
        validateRequest(request);

        JobPost jobPost = new JobPost();
        jobPost.setCompanyId(company.getId());
        jobPost.setStatus(STATUS_PENDING);
        jobPost.setViewCount(0);
        jobPost.setFavoriteCount(0);
        jobPost.setApplicationCount(0);
        jobPost.setDeleted(0);
        copyRequestFields(request, jobPost);
        jobPostMapper.insert(jobPost);

        replaceJobSkills(jobPost.getId(), request.getSkills());
        evictJobCaches(jobPost.getId());
        return buildDetail(jobPostMapper.selectById(jobPost.getId()), company);
    }

    @Override
    @Transactional
    public JobPostVO updateJob(
            Long companyUserId,
            Long jobId,
            JobPostRequest request
    ) {
        CompanyProfile company = requireCompanyProfile(companyUserId);
        JobPost jobPost = requireOwnedJob(company, jobId);
        validateRequest(request);

        copyRequestFields(request, jobPost);
        jobPost.setStatus(STATUS_PENDING);
        jobPost.setAuditRemark(null);
        jobPostMapper.updateById(jobPost);

        replaceJobSkills(jobPost.getId(), request.getSkills());
        evictJobCaches(jobPost.getId());
        return buildDetail(jobPostMapper.selectById(jobPost.getId()), company);
    }

    @Override
    public JobPostVO getEnterpriseJob(Long companyUserId, Long jobId) {
        CompanyProfile company = requireCompanyProfile(companyUserId);
        JobPost jobPost = requireOwnedJob(company, jobId);
        return buildDetail(jobPost, company);
    }

    @Override
    public PageResult<JobPost> listEnterpriseJobs(
            Long companyUserId,
            long current,
            long size,
            String status,
            String keyword
    ) {
        CompanyProfile company = requireCompanyProfile(companyUserId);
        String normalizedStatus = normalizeText(status);
        String normalizedKeyword = normalizeText(keyword);

        Page<JobPost> page = Page.of(current, size);
        Page<JobPost> result = jobPostMapper.selectPage(
                page,
                Wrappers.<JobPost>lambdaQuery()
                        .eq(JobPost::getCompanyId, company.getId())
                        .eq(
                                normalizedStatus != null,
                                JobPost::getStatus,
                                normalizedStatus
                        )
                        .and(
                                normalizedKeyword != null,
                                wrapper -> wrapper
                                        .like(JobPost::getTitle, normalizedKeyword)
                                        .or()
                                        .like(JobPost::getCategory, normalizedKeyword)
                        )
                        .orderByDesc(JobPost::getUpdatedAt)
                        .orderByDesc(JobPost::getId)
        );

        return PageResult.of(
                result.getCurrent(),
                result.getSize(),
                result.getTotal(),
                result.getPages(),
                result.getRecords()
        );
    }

    private CompanyProfile requireCompanyProfile(Long userId) {
        CompanyProfile profile = companyProfileMapper.selectOne(
                Wrappers.<CompanyProfile>lambdaQuery()
                        .eq(CompanyProfile::getUserId, userId)
        );
        if (profile == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "请先完善企业画像后再发布岗位"
            );
        }
        return profile;
    }

    private JobPost requireOwnedJob(CompanyProfile company, Long jobId) {
        JobPost jobPost = jobPostMapper.selectById(jobId);
        if (jobPost == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        if (!company.getId().equals(jobPost.getCompanyId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作该岗位");
        }
        return jobPost;
    }

    private void validateRequest(JobPostRequest request) {
        if (
                request.getSalaryMin() != null
                        && request.getSalaryMax() != null
                        && request.getSalaryMin() > request.getSalaryMax()
        ) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "最低薪资不能高于最高薪资"
            );
        }
        if (
                request.getExperienceMin() != null
                        && request.getExperienceMax() != null
                        && request.getExperienceMin() > request.getExperienceMax()
        ) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "最低经验年限不能高于最高经验年限"
            );
        }
        if (
                request.getExpiredAt() != null
                        && !request.getExpiredAt().isAfter(LocalDateTime.now())
        ) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "岗位截止时间必须晚于当前时间"
            );
        }
    }

    private void copyRequestFields(JobPostRequest request, JobPost jobPost) {
        jobPost.setTitle(request.getTitle().trim());
        jobPost.setCategory(request.getCategory().trim());
        jobPost.setCity(request.getCity().trim());
        jobPost.setDistrict(normalizeText(request.getDistrict()));
        jobPost.setSalaryMin(request.getSalaryMin());
        jobPost.setSalaryMax(request.getSalaryMax());
        jobPost.setSalaryMonths(
                request.getSalaryMonths() == null ? 12 : request.getSalaryMonths()
        );
        jobPost.setEducationReq(normalizeText(request.getEducationReq()));
        jobPost.setMajorReq(normalizeText(request.getMajorReq()));
        jobPost.setExperienceMin(request.getExperienceMin());
        jobPost.setExperienceMax(request.getExperienceMax());
        jobPost.setDescription(request.getDescription().trim());
        jobPost.setRequirement(normalizeText(request.getRequirement()));
        jobPost.setBenefits(normalizeText(request.getBenefits()));
        jobPost.setHeadcount(request.getHeadcount() == null ? 1 : request.getHeadcount());
        jobPost.setExpiredAt(request.getExpiredAt());
    }

    private void replaceJobSkills(Long jobId, List<JobSkillRequest> requests) {
        List<JobSkillRequest> safeRequests = requests == null ? List.of() : requests;
        Set<Long> seenSkillIds = new HashSet<>();
        for (JobSkillRequest request : safeRequests) {
            if (!seenSkillIds.add(request.getSkillId())) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "岗位技能要求中不能包含重复技能"
                );
            }
        }

        if (!seenSkillIds.isEmpty()) {
            long activeSkillCount = skillTagMapper.selectCount(
                    Wrappers.<SkillTag>lambdaQuery()
                            .in(SkillTag::getId, seenSkillIds)
                            .eq(SkillTag::getStatus, 1)
            );
            if (activeSkillCount != seenSkillIds.size()) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "岗位技能要求包含不存在或已停用的技能"
                );
            }
        }

        jobSkillMapper.delete(
                Wrappers.<JobSkill>lambdaQuery()
                        .eq(JobSkill::getJobId, jobId)
        );
        for (JobSkillRequest request : safeRequests) {
            JobSkill jobSkill = new JobSkill();
            jobSkill.setJobId(jobId);
            jobSkill.setSkillId(request.getSkillId());
            jobSkill.setRequiredLevel(request.getRequiredLevel());
            jobSkill.setWeight(
                    request.getWeight() == null
                            ? BigDecimal.ONE
                            : request.getWeight()
            );
            jobSkillMapper.insert(jobSkill);
        }
    }

    private JobPostVO buildDetail(JobPost jobPost, CompanyProfile company) {
        List<JobSkill> jobSkills = jobSkillMapper.selectList(
                Wrappers.<JobSkill>lambdaQuery()
                        .eq(JobSkill::getJobId, jobPost.getId())
        );
        List<Long> skillIds = jobSkills.stream()
                .map(JobSkill::getSkillId)
                .toList();
        Map<Long, SkillTag> skillTagMap = skillIds.isEmpty()
                ? Map.of()
                : skillTagMapper.selectBatchIds(skillIds)
                        .stream()
                        .collect(Collectors.toMap(SkillTag::getId, Function.identity()));

        List<JobSkillVO> skills = jobSkills.stream()
                .filter(item -> skillTagMap.containsKey(item.getSkillId()))
                .map(item -> {
                    SkillTag tag = skillTagMap.get(item.getSkillId());
                    return new JobSkillVO(
                            tag.getId(),
                            tag.getSkillName(),
                            tag.getCategory(),
                            item.getRequiredLevel(),
                            item.getWeight()
                    );
                })
                .toList();

        return new JobPostVO(jobPost, company.getCompanyName(), skills);
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void evictJobCaches(Long jobId) {
        cacheService.delete("job:detail:" + jobId);
        cacheService.deleteByPattern("recommendation:*");
        cacheService.delete("statistics:overview");
    }
}
