package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.PublicJobService;
import com.smh.jobmatching.vo.JobDetailVO;
import com.smh.jobmatching.vo.JobSummaryVO;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开岗位搜索和详情接口。
 */
@RestController
@RequestMapping("/api/jobs")
public class PublicJobController {

    private final PublicJobService publicJobService;

    public PublicJobController(PublicJobService publicJobService) {
        this.publicJobService = publicJobService;
    }

    @GetMapping
    public Result<PageResult<JobSummaryVO>> listJobs(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String educationReq,
            @RequestParam(required = false) Integer salaryMin,
            @RequestParam(required = false) Integer salaryMax,
            @RequestParam(required = false) Long skillId,
            @RequestParam(required = false, defaultValue = "latest") String sort
    ) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        return Result.success(
                publicJobService.listJobs(
                        safeCurrent,
                        safeSize,
                        keyword,
                        category,
                        city,
                        educationReq,
                        salaryMin,
                        salaryMax,
                        skillId,
                        sort
                )
        );
    }

    @GetMapping("/{jobId}")
    public Result<JobDetailVO> getJobDetail(
            @PathVariable Long jobId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        Long studentId = loginUser != null
                && "STUDENT".equals(loginUser.getRoleCode())
                ? loginUser.getUserId()
                : null;
        return Result.success(publicJobService.getJobDetail(jobId, studentId));
    }
}
