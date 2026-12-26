package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.AuditRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.service.AdminAuditService;
import com.smh.jobmatching.service.RedisCacheService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 管理员对企业和岗位的审核服务。
 */
@Service
public class AdminAuditServiceImpl implements AdminAuditService {

    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";
    private static final String ONLINE = "ONLINE";

    private final CompanyProfileMapper companyProfileMapper;
    private final JobPostMapper jobPostMapper;
    private final RedisCacheService cacheService;

    public AdminAuditServiceImpl(
            CompanyProfileMapper companyProfileMapper,
            JobPostMapper jobPostMapper,
            RedisCacheService cacheService
    ) {
        this.companyProfileMapper = companyProfileMapper;
        this.jobPostMapper = jobPostMapper;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<CompanyProfile> listCompanies(
            long current,
            long size,
            String auditStatus,
            String keyword
    ) {
        String normalizedStatus = normalizeText(auditStatus);
        String normalizedKeyword = normalizeText(keyword);
        Page<CompanyProfile> page = Page.of(current, size);
        Page<CompanyProfile> result = companyProfileMapper.selectPage(
                page,
                Wrappers.<CompanyProfile>lambdaQuery()
                        .eq(
                                normalizedStatus != null,
                                CompanyProfile::getAuditStatus,
                                normalizedStatus
                        )
                        .and(
                                normalizedKeyword != null,
                                wrapper -> wrapper
                                        .like(
                                                CompanyProfile::getCompanyName,
                                                normalizedKeyword
                                        )
                                        .or()
                                        .like(
                                                CompanyProfile::getIndustry,
                                                normalizedKeyword
                                        )
                                        .or()
                                        .like(
                                                CompanyProfile::getCity,
                                                normalizedKeyword
                                        )
                        )
                        .orderByDesc(CompanyProfile::getUpdatedAt)
                        .orderByDesc(CompanyProfile::getId)
        );
        return toPageResult(result);
    }

    @Override
    @Transactional
    public CompanyProfile auditCompany(
            Long adminUserId,
            Long companyId,
            AuditRequest request
    ) {
        CompanyProfile company = companyProfileMapper.selectById(companyId);
        if (company == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "企业不存在");
        }

        String status = request.getStatus().trim();
        String remark = normalizeText(request.getRemark());
        validateRejectRemark(status, remark);

        companyProfileMapper.update(
                null,
                Wrappers.<CompanyProfile>lambdaUpdate()
                        .eq(CompanyProfile::getId, companyId)
                        .set(CompanyProfile::getAuditStatus, status)
                        .set(CompanyProfile::getAuditRemark, remark)
                        .set(CompanyProfile::getAuditedBy, adminUserId)
                        .set(CompanyProfile::getAuditedAt, LocalDateTime.now())
        );
        cacheService.delete("statistics:overview");
        return companyProfileMapper.selectById(companyId);
    }

    @Override
    public PageResult<JobPost> listJobs(
            long current,
            long size,
            String status,
            String keyword
    ) {
        String normalizedStatus = normalizeText(status);
        String normalizedKeyword = normalizeText(keyword);
        Page<JobPost> page = Page.of(current, size);
        Page<JobPost> result = jobPostMapper.selectPage(
                page,
                Wrappers.<JobPost>lambdaQuery()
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
                                        .or()
                                        .like(JobPost::getCity, normalizedKeyword)
                        )
                        .orderByDesc(JobPost::getUpdatedAt)
                        .orderByDesc(JobPost::getId)
        );
        return toPageResult(result);
    }

    @Override
    @Transactional
    public JobPost auditJob(Long jobId, AuditRequest request) {
        JobPost jobPost = jobPostMapper.selectById(jobId);
        if (jobPost == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }

        String decision = request.getStatus().trim();
        String remark = normalizeText(request.getRemark());
        validateRejectRemark(decision, remark);

        String targetStatus;
        LocalDateTime publishedAt = jobPost.getPublishedAt();
        if (APPROVED.equals(decision)) {
            CompanyProfile company = companyProfileMapper.selectById(
                    jobPost.getCompanyId()
            );
            if (company == null || !APPROVED.equals(company.getAuditStatus())) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "请先审核通过该企业"
                );
            }
            targetStatus = ONLINE;
            if (publishedAt == null) {
                publishedAt = LocalDateTime.now();
            }
        } else {
            targetStatus = REJECTED;
            publishedAt = null;
        }

        jobPostMapper.update(
                null,
                Wrappers.<JobPost>lambdaUpdate()
                        .eq(JobPost::getId, jobId)
                        .set(JobPost::getStatus, targetStatus)
                        .set(JobPost::getAuditRemark, remark)
                        .set(JobPost::getPublishedAt, publishedAt)
        );
        cacheService.delete("job:detail:" + jobId);
        cacheService.deleteByPattern("recommendation:*");
        cacheService.delete("statistics:overview");
        return jobPostMapper.selectById(jobId);
    }

    private void validateRejectRemark(String status, String remark) {
        if (REJECTED.equals(status) && remark == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "驳回时必须填写审核意见"
            );
        }
    }

    private <T> PageResult<T> toPageResult(Page<T> page) {
        return PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getPages(),
                page.getRecords()
        );
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
