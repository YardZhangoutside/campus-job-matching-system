package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.ResumeRequest;
import com.smh.jobmatching.entity.Resume;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.ResumeFileStorageService;
import com.smh.jobmatching.service.ResumeService;
import com.smh.jobmatching.vo.FileUploadVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 当前学生的简历管理接口。
 */
@RestController
@RequestMapping("/api/student/resumes")
@PreAuthorize("hasRole('STUDENT')")
public class ResumeController {

    private final ResumeService resumeService;
    private final ResumeFileStorageService resumeFileStorageService;

    public ResumeController(
            ResumeService resumeService,
            ResumeFileStorageService resumeFileStorageService
    ) {
        this.resumeService = resumeService;
        this.resumeFileStorageService = resumeFileStorageService;
    }

    @GetMapping
    public Result<List<Resume>> listResumes(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return Result.success(
                resumeService.listResumes(requireUserId(loginUser))
        );
    }

    @GetMapping("/{resumeId}")
    public Result<Resume> getResume(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long resumeId
    ) {
        return Result.success(
                resumeService.getResume(requireUserId(loginUser), resumeId)
        );
    }

    @PostMapping
    public Result<Resume> createResume(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody ResumeRequest request
    ) {
        return Result.success(
                "简历创建成功",
                resumeService.createResume(requireUserId(loginUser), request)
        );
    }

    @PutMapping("/{resumeId}")
    public Result<Resume> updateResume(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long resumeId,
            @Valid @RequestBody ResumeRequest request
    ) {
        return Result.success(
                "简历修改成功",
                resumeService.updateResume(
                        requireUserId(loginUser),
                        resumeId,
                        request
                )
        );
    }

    @PutMapping("/{resumeId}/default")
    public Result<Resume> setDefaultResume(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long resumeId
    ) {
        return Result.success(
                "默认简历设置成功",
                resumeService.setDefaultResume(
                        requireUserId(loginUser),
                        resumeId
                )
        );
    }

    @DeleteMapping("/{resumeId}")
    public Result<Void> deleteResume(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long resumeId
    ) {
        resumeService.deleteResume(requireUserId(loginUser), resumeId);
        return Result.success("简历删除成功", null);
    }

    @PostMapping("/upload")
    public Result<FileUploadVO> uploadResumeFile(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam("file") MultipartFile file
    ) {
        return Result.success(
                "简历文件上传成功",
                resumeFileStorageService.storeResumeFile(
                        requireUserId(loginUser),
                        file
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
