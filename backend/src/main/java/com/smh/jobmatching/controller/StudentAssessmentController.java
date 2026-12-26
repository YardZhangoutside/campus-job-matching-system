package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.AssessmentSubmitRequest;
import com.smh.jobmatching.entity.AbilityAssessment;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前学生的能力测评接口。
 */
@RestController
@RequestMapping("/api/student/assessments")
@PreAuthorize("hasRole('STUDENT')")
public class StudentAssessmentController {

    private final AssessmentService assessmentService;

    public StudentAssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @PostMapping
    public Result<AbilityAssessment> submitAssessment(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody AssessmentSubmitRequest request
    ) {
        return Result.success(
                "能力测评提交成功",
                assessmentService.submitAssessment(
                        requireUserId(loginUser),
                        request
                )
        );
    }

    @GetMapping
    public Result<List<AbilityAssessment>> listAssessments(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return Result.success(
                assessmentService.listAssessments(requireUserId(loginUser))
        );
    }

    @GetMapping("/latest")
    public Result<AbilityAssessment> getLatestAssessment(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return Result.success(
                assessmentService.getLatestAssessment(requireUserId(loginUser))
        );
    }

    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
