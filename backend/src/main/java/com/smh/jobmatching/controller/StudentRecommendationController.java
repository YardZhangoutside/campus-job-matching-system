package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.RecommendationService;
import com.smh.jobmatching.vo.RecommendedJobVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前学生的岗位推荐接口。
 */
@RestController
@RequestMapping("/api/student/recommendations")
@PreAuthorize("hasRole('STUDENT')")
public class StudentRecommendationController {

    private final RecommendationService recommendationService;

    public StudentRecommendationController(
            RecommendationService recommendationService
    ) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public Result<PageResult<RecommendedJobVO>> recommend(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(defaultValue = "false") boolean includeApplied
    ) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return Result.success(
                recommendationService.recommend(
                        loginUser.getUserId(),
                        Math.max(current, 1),
                        Math.min(Math.max(size, 1), 50),
                        includeApplied
                )
        );
    }
}
