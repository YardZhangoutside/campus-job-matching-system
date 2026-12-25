package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.dto.JobPostRequest;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.vo.JobPostVO;

public interface JobPostService {

    JobPostVO createJob(Long companyUserId, JobPostRequest request);

    JobPostVO updateJob(Long companyUserId, Long jobId, JobPostRequest request);

    JobPostVO getEnterpriseJob(Long companyUserId, Long jobId);

    PageResult<JobPost> listEnterpriseJobs(
            Long companyUserId,
            long current,
            long size,
            String status,
            String keyword
    );
}
