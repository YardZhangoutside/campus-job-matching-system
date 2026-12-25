package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.vo.RecommendedJobVO;

public interface RecommendationService {

    PageResult<RecommendedJobVO> recommend(
            Long studentId,
            long current,
            long size,
            boolean includeApplied
    );
}
