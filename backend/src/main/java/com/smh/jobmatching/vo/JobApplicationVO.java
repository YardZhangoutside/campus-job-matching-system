package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class JobApplicationVO {

    private final Long id;
    private final Long jobId;
    private final String jobTitle;
    private final String companyName;
    private final Long studentId;
    private final String studentUsername;
    private final String studentRealName;
    private final String studentPhone;
    private final String studentEmail;
    private final String studentCollege;
    private final String studentMajor;
    private final Long resumeId;
    private final String resumeName;
    private final String fileName;
    private final String fileUrl;
    private final String parsedText;
    private final String status;
    private final String coverLetter;
    private final String enterpriseRemark;
    private final String source;
    private final LocalDateTime submittedAt;
    private final LocalDateTime viewedAt;
    private final LocalDateTime interviewAt;
    private final LocalDateTime updatedAt;
}
