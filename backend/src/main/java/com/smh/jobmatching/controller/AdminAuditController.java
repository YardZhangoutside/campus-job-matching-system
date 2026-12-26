package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.AuditRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.AdminAuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员企业和岗位审核接口。
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

    private final AdminAuditService adminAuditService;

    public AdminAuditController(AdminAuditService adminAuditService) {
        this.adminAuditService = adminAuditService;
    }

    @GetMapping("/companies")
    public Result<PageResult<CompanyProfile>> listCompanies(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String keyword
    ) {
        return Result.success(
                adminAuditService.listCompanies(
                        safeCurrent(current),
                        safeSize(size),
                        auditStatus,
                        keyword
                )
        );
    }

    @PutMapping("/companies/{companyId}/audit")
    public Result<CompanyProfile> auditCompany(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long companyId,
            @Valid @RequestBody AuditRequest request
    ) {
        return Result.success(
                "企业审核完成",
                adminAuditService.auditCompany(
                        requireUserId(loginUser),
                        companyId,
                        request
                )
        );
    }

    @GetMapping("/jobs")
    public Result<PageResult<JobPost>> listJobs(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        return Result.success(
                adminAuditService.listJobs(
                        safeCurrent(current),
                        safeSize(size),
                        status,
                        keyword
                )
        );
    }

    @PutMapping("/jobs/{jobId}/audit")
    public Result<JobPost> auditJob(
            @PathVariable Long jobId,
            @Valid @RequestBody AuditRequest request
    ) {
        return Result.success("岗位审核完成", adminAuditService.auditJob(jobId, request));
    }

    private long safeCurrent(long current) {
        return Math.max(current, 1);
    }

    private long safeSize(long size) {
        return Math.min(Math.max(size, 1), 100);
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
