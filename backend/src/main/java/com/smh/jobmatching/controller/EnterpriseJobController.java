package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.JobPostRequest;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.JobPostService;
import com.smh.jobmatching.vo.JobPostVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 企业岗位管理接口。
 */
@RestController
@RequestMapping("/api/enterprise/jobs")
@PreAuthorize("hasRole('ENTERPRISE')")
public class EnterpriseJobController {

    private final JobPostService jobPostService;

    public EnterpriseJobController(JobPostService jobPostService) {
        this.jobPostService = jobPostService;
    }

    @PostMapping
    public Result<JobPostVO> createJob(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody JobPostRequest request
    ) {
        return Result.success(
                "岗位提交成功，等待审核",
                jobPostService.createJob(requireUserId(loginUser), request)
        );
    }

    @PutMapping("/{jobId}")
    public Result<JobPostVO> updateJob(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long jobId,
            @Valid @RequestBody JobPostRequest request
    ) {
        return Result.success(
                "岗位修改成功，等待重新审核",
                jobPostService.updateJob(requireUserId(loginUser), jobId, request)
        );
    }

    @GetMapping("/{jobId}")
    public Result<JobPostVO> getJob(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long jobId
    ) {
        return Result.success(
                jobPostService.getEnterpriseJob(requireUserId(loginUser), jobId)
        );
    }

    @GetMapping
    public Result<PageResult<JobPost>> listJobs(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        return Result.success(
                jobPostService.listEnterpriseJobs(
                        requireUserId(loginUser),
                        safeCurrent,
                        safeSize,
                        status,
                        keyword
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
