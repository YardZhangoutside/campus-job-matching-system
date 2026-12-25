package com.smh.jobmatching.service;

import com.smh.jobmatching.dto.ResumeRequest;
import com.smh.jobmatching.entity.Resume;

import java.util.List;

public interface ResumeService {

    List<Resume> listResumes(Long studentId);

    Resume getResume(Long studentId, Long resumeId);

    Resume createResume(Long studentId, ResumeRequest request);

    Resume updateResume(Long studentId, Long resumeId, ResumeRequest request);

    Resume setDefaultResume(Long studentId, Long resumeId);

    void deleteResume(Long studentId, Long resumeId);
}
