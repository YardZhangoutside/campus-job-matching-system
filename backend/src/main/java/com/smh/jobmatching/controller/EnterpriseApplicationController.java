package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.ApplicationStatusRequest;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.JobApplicationService;
import com.smh.jobmatching.vo.JobApplicationVO;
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
 * 企业端岗位投递处理接口。
 */
@RestController
@RequestMapping("/api/enterprise/applications")
@PreAuthorize("hasRole('ENTERPRISE')")
public class EnterpriseApplicationController {

    private final JobApplicationService applicationService;

    public EnterpriseApplicationController(JobApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public Result<PageResult<JobApplicationVO>> listApplications(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long jobId
    ) {
        return Result.success(
                applicationService.listEnterpriseApplications(
                        requireUserId(loginUser),
                        Math.max(current, 1),
                        Math.min(Math.max(size, 1), 100),
                        status,
                        jobId
                )
        );
    }

    @GetMapping("/{applicationId}")
    public Result<JobApplicationVO> getApplication(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long applicationId
    ) {
        return Result.success(
                applicationService.getEnterpriseApplication(
                        requireUserId(loginUser),
                        applicationId
                )
        );
    }

    @PutMapping("/{applicationId}/status")
    public Result<JobApplicationVO> updateStatus(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationStatusRequest request
    ) {
        return Result.success(
                "投递状态更新成功",
                applicationService.updateApplicationStatus(
                        requireUserId(loginUser),
                        applicationId,
                        request
                )
        );
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
