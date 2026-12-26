package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.StudentProfileRequest;
import com.smh.jobmatching.entity.StudentProfile;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前学生的画像接口。
 */
@RestController
@RequestMapping("/api/student/profile")
@PreAuthorize("hasRole('STUDENT')")
public class StudentProfileController {

    private final ProfileService profileService;

    public StudentProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Result<StudentProfile> getProfile(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        Long userId = requireUserId(loginUser);
        return Result.success(profileService.getStudentProfile(userId));
    }

    @PutMapping
    public Result<StudentProfile> saveProfile(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody StudentProfileRequest request
    ) {
        Long userId = requireUserId(loginUser);
        return Result.success(
                "学生画像保存成功",
                profileService.saveStudentProfile(userId, request)
        );
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
