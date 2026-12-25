package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.dto.AuditRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobPost;

public interface AdminAuditService {

    PageResult<CompanyProfile> listCompanies(
            long current,
            long size,
            String auditStatus,
            String keyword
    );

    CompanyProfile auditCompany(
            Long adminUserId,
            Long companyId,
            AuditRequest request
    );

    PageResult<JobPost> listJobs(
            long current,
            long size,
            String status,
            String keyword
    );

    JobPost auditJob(Long jobId, AuditRequest request);
}
