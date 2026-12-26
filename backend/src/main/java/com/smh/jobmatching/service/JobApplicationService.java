package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.dto.ApplicationCreateRequest;
import com.smh.jobmatching.dto.ApplicationStatusRequest;
import com.smh.jobmatching.vo.JobApplicationVO;

public interface JobApplicationService {

    JobApplicationVO apply(Long studentId, ApplicationCreateRequest request);

    PageResult<JobApplicationVO> listStudentApplications(
            Long studentId,
            long current,
            long size,
            String status
    );

    JobApplicationVO getStudentApplication(Long studentId, Long applicationId);

    void withdrawApplication(Long studentId, Long applicationId);

    PageResult<JobApplicationVO> listEnterpriseApplications(
            Long companyUserId,
            long current,
            long size,
            String status,
            Long jobId
    );

    JobApplicationVO getEnterpriseApplication(
            Long companyUserId,
            Long applicationId
    );

    JobApplicationVO updateApplicationStatus(
            Long companyUserId,
            Long applicationId,
            ApplicationStatusRequest request
    );
}
