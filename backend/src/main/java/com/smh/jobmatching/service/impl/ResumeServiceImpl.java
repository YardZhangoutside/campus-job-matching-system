package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.ResumeRequest;
import com.smh.jobmatching.entity.JobApplication;
import com.smh.jobmatching.entity.Resume;
import com.smh.jobmatching.mapper.JobApplicationMapper;
import com.smh.jobmatching.mapper.ResumeMapper;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.service.ResumeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 学生简历增删改查与默认简历管理。
 */
@Service
public class ResumeServiceImpl implements ResumeService {

    private final ResumeMapper resumeMapper;
    private final JobApplicationMapper jobApplicationMapper;
    private final RedisCacheService cacheService;

    public ResumeServiceImpl(
            ResumeMapper resumeMapper,
            JobApplicationMapper jobApplicationMapper,
            RedisCacheService cacheService
    ) {
        this.resumeMapper = resumeMapper;
        this.jobApplicationMapper = jobApplicationMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<Resume> listResumes(Long studentId) {
        return resumeMapper.selectList(
                Wrappers.<Resume>lambdaQuery()
                        .eq(Resume::getStudentId, studentId)
                        .orderByDesc(Resume::getIsDefault)
                        .orderByDesc(Resume::getUpdatedAt)
                        .orderByDesc(Resume::getId)
        );
    }

    @Override
    public Resume getResume(Long studentId, Long resumeId) {
        return requireOwnedResume(studentId, resumeId);
    }

    @Override
    @Transactional
    public Resume createResume(Long studentId, ResumeRequest request) {
        boolean firstResume = resumeMapper.selectCount(
                Wrappers.<Resume>lambdaQuery()
                        .eq(Resume::getStudentId, studentId)
        ) == 0;

        Resume resume = new Resume();
        resume.setStudentId(studentId);
        resume.setIsDefault(firstResume ? 1 : 0);
        resume.setDeleted(0);
        copyRequestFields(request, resume);
        resumeMapper.insert(resume);
        cacheService.delete("statistics:overview");
        return resumeMapper.selectById(resume.getId());
    }

    @Override
    @Transactional
    public Resume updateResume(
            Long studentId,
            Long resumeId,
            ResumeRequest request
    ) {
        Resume resume = requireOwnedResume(studentId, resumeId);
        copyRequestFields(request, resume);
        resumeMapper.updateById(resume);
        return resumeMapper.selectById(resumeId);
    }

    @Override
    @Transactional
    public Resume setDefaultResume(Long studentId, Long resumeId) {
        Resume resume = requireOwnedResume(studentId, resumeId);
        resumeMapper.update(
                null,
                Wrappers.<Resume>lambdaUpdate()
                        .eq(Resume::getStudentId, studentId)
                        .set(Resume::getIsDefault, 0)
        );
        resumeMapper.update(
                null,
                Wrappers.<Resume>lambdaUpdate()
                        .eq(Resume::getId, resume.getId())
                        .set(Resume::getIsDefault, 1)
        );
        return resumeMapper.selectById(resumeId);
    }

    @Override
    @Transactional
    public void deleteResume(Long studentId, Long resumeId) {
        Resume resume = requireOwnedResume(studentId, resumeId);
        boolean used = jobApplicationMapper.exists(
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getResumeId, resumeId)
        );
        if (used) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "该简历已用于岗位投递，不能删除"
            );
        }

        boolean wasDefault = Integer.valueOf(1).equals(resume.getIsDefault());
        resumeMapper.deleteById(resumeId);
        cacheService.delete("statistics:overview");
        if (wasDefault) {
            Resume nextDefault = resumeMapper.selectOne(
                    Wrappers.<Resume>lambdaQuery()
                            .eq(Resume::getStudentId, studentId)
                            .orderByDesc(Resume::getUpdatedAt)
                            .orderByDesc(Resume::getId)
                            .last("LIMIT 1")
            );
            if (nextDefault != null) {
                resumeMapper.update(
                        null,
                        Wrappers.<Resume>lambdaUpdate()
                                .eq(Resume::getId, nextDefault.getId())
                                .set(Resume::getIsDefault, 1)
                );
            }
        }
    }

    private Resume requireOwnedResume(Long studentId, Long resumeId) {
        Resume resume = resumeMapper.selectOne(
                Wrappers.<Resume>lambdaQuery()
                        .eq(Resume::getId, resumeId)
                        .eq(Resume::getStudentId, studentId)
        );
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "简历不存在");
        }
        return resume;
    }

    private void copyRequestFields(ResumeRequest request, Resume resume) {
        resume.setResumeName(request.getResumeName().trim());
        resume.setFileName(normalizeText(request.getFileName()));
        resume.setFileUrl(normalizeText(request.getFileUrl()));
        resume.setParsedText(normalizeText(request.getParsedText()));
        resume.setEducationExperience(normalizeText(request.getEducationExperience()));
        resume.setProjectExperience(normalizeText(request.getProjectExperience()));
        resume.setWorkExperience(normalizeText(request.getWorkExperience()));
        resume.setCertificates(normalizeText(request.getCertificates()));
        resume.setSelfEvaluation(normalizeText(request.getSelfEvaluation()));
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
