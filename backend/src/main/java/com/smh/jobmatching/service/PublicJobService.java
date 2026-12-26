package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.vo.JobDetailVO;
import com.smh.jobmatching.vo.JobSummaryVO;

public interface PublicJobService {

    PageResult<JobSummaryVO> listJobs(
            long current,
            long size,
            String keyword,
            String category,
            String city,
            String educationReq,
            Integer salaryMin,
            Integer salaryMax,
            Long skillId,
            String sort
    );

    JobDetailVO getJobDetail(Long jobId, Long studentId);
}
