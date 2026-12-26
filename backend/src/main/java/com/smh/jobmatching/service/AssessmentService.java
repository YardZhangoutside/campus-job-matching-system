package com.smh.jobmatching.service;

import com.smh.jobmatching.dto.AssessmentSubmitRequest;
import com.smh.jobmatching.entity.AbilityAssessment;

import java.util.List;

public interface AssessmentService {

    AbilityAssessment submitAssessment(
            Long studentId,
            AssessmentSubmitRequest request
    );

    List<AbilityAssessment> listAssessments(Long studentId);

    AbilityAssessment getLatestAssessment(Long studentId);
}
