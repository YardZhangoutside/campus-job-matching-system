package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.CompanyProfileRequest;
import com.smh.jobmatching.entity.CompanyProfile;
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
 * 当前企业的画像接口。
 */
@RestController
@RequestMapping("/api/enterprise/profile")
@PreAuthorize("hasRole('ENTERPRISE')")
public class CompanyProfileController {

    private final ProfileService profileService;

    public CompanyProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Result<CompanyProfile> getProfile(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        Long userId = requireUserId(loginUser);
        return Result.success(profileService.getCompanyProfile(userId));
    }

    @PutMapping
    public Result<CompanyProfile> saveProfile(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody CompanyProfileRequest request
    ) {
        Long userId = requireUserId(loginUser);
        return Result.success(
                "企业画像保存成功",
                profileService.saveCompanyProfile(userId, request)
        );
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
