package com.smh.jobmatching.service;

import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.vo.JobSummaryVO;

public interface FavoriteService {

    boolean addFavorite(Long studentId, Long jobId);

    void removeFavorite(Long studentId, Long jobId);

    boolean isFavorite(Long studentId, Long jobId);

    PageResult<JobSummaryVO> listFavorites(Long studentId, long current, long size);
}
