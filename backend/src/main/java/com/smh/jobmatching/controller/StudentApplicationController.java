package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.ApplicationCreateRequest;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.JobApplicationService;
import com.smh.jobmatching.vo.JobApplicationVO;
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
 * 学生岗位投递接口。
 */
@RestController
@RequestMapping("/api/student/applications")
@PreAuthorize("hasRole('STUDENT')")
public class StudentApplicationController {

    private final JobApplicationService applicationService;

    public StudentApplicationController(JobApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public Result<JobApplicationVO> apply(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody ApplicationCreateRequest request
    ) {
        return Result.success(
                "岗位投递成功",
                applicationService.apply(requireUserId(loginUser), request)
        );
    }

    @GetMapping
    public Result<PageResult<JobApplicationVO>> listApplications(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status
    ) {
        return Result.success(
                applicationService.listStudentApplications(
                        requireUserId(loginUser),
                        Math.max(current, 1),
                        Math.min(Math.max(size, 1), 100),
                        status
                )
        );
    }

    @GetMapping("/{applicationId}")
    public Result<JobApplicationVO> getApplication(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long applicationId
    ) {
        return Result.success(
                applicationService.getStudentApplication(
                        requireUserId(loginUser),
                        applicationId
                )
        );
    }

    @PutMapping("/{applicationId}/withdraw")
    public Result<Void> withdrawApplication(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long applicationId
    ) {
        applicationService.withdrawApplication(
                requireUserId(loginUser),
                applicationId
        );
        return Result.success("投递已撤回", null);
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
