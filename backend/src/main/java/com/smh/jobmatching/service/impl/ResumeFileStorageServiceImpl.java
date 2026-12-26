package com.smh.jobmatching.service.impl;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.service.ResumeFileStorageService;
import com.smh.jobmatching.vo.FileUploadVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 将学生简历文件保存到本地受限目录。
 */
@Service
public class ResumeFileStorageServiceImpl implements ResumeFileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of(".pdf", ".doc", ".docx", ".txt");

    private final Path baseDirectory;

    public ResumeFileStorageServiceImpl(
            @Value("${app.upload-dir:uploads}") String uploadDir
    ) {
        this.baseDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public FileUploadVO storeResumeFile(Long studentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择简历文件");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件名不能为空");
        }
        originalName = Paths.get(originalName).getFileName().toString();

        String extension = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "仅支持 PDF、DOC、DOCX 和 TXT 格式的简历文件"
            );
        }

        String storedName = UUID.randomUUID() + extension;
        Path studentDirectory = baseDirectory
                .resolve("resumes")
                .resolve(String.valueOf(studentId))
                .normalize();
        if (!studentDirectory.startsWith(baseDirectory)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件路径不合法");
        }

        try {
            Files.createDirectories(studentDirectory);
            Path target = studentDirectory.resolve(storedName).normalize();
            file.transferTo(target);
        } catch (IOException exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    "简历文件保存失败"
            );
        }

        String fileUrl = "/uploads/resumes/" + studentId + "/" + storedName;
        return new FileUploadVO(originalName, fileUrl);
    }

    private String getExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0) {
            return "";
        }
        return fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
    }
}
