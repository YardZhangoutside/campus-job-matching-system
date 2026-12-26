package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.StudentSkillBatchRequest;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.SkillService;
import com.smh.jobmatching.vo.StudentSkillVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前学生技能接口。
 */
@RestController
@RequestMapping("/api/student/skills")
@PreAuthorize("hasRole('STUDENT')")
public class StudentSkillController {

    private final SkillService skillService;

    public StudentSkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public Result<List<StudentSkillVO>> getStudentSkills(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return Result.success(
                skillService.getStudentSkills(requireUserId(loginUser))
        );
    }

    @PutMapping
    public Result<List<StudentSkillVO>> replaceStudentSkills(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody StudentSkillBatchRequest request
    ) {
        return Result.success(
                "学生技能保存成功",
                skillService.replaceStudentSkills(
                        requireUserId(loginUser),
                        request.getSkills()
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
