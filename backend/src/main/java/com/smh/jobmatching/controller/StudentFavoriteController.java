package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.FavoriteService;
import com.smh.jobmatching.vo.JobSummaryVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前学生的岗位收藏接口。
 */
@RestController
@RequestMapping("/api/student/favorites")
@PreAuthorize("hasRole('STUDENT')")
public class StudentFavoriteController {

    private final FavoriteService favoriteService;

    public StudentFavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public Result<PageResult<JobSummaryVO>> listFavorites(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size
    ) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        return Result.success(
                favoriteService.listFavorites(
                        requireUserId(loginUser),
                        safeCurrent,
                        safeSize
                )
        );
    }

    @PostMapping("/{jobId}")
    public Result<Boolean> addFavorite(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long jobId
    ) {
        return Result.success(
                "岗位收藏成功",
                favoriteService.addFavorite(requireUserId(loginUser), jobId)
        );
    }

    @DeleteMapping("/{jobId}")
    public Result<Void> removeFavorite(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long jobId
    ) {
        favoriteService.removeFavorite(requireUserId(loginUser), jobId);
        return Result.success("已取消收藏", null);
    }

    @GetMapping("/{jobId}/status")
    public Result<Boolean> favoriteStatus(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long jobId
    ) {
        return Result.success(
                favoriteService.isFavorite(requireUserId(loginUser), jobId)
        );
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
