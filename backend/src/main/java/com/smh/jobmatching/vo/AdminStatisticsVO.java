package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class AdminStatisticsVO {

    private final long totalUsers;
    private final long studentCount;
    private final long enterpriseCount;
    private final long companyCount;
    private final long pendingCompanyCount;
    private final long jobCount;
    private final long onlineJobCount;
    private final long pendingJobCount;
    private final long resumeCount;
    private final long favoriteCount;
    private final long applicationCount;
    private final List<NameValueVO> applicationStatus;
    private final List<NameValueVO> jobsByCategory;
    private final List<NameValueVO> jobsByCity;
    private final List<NameValueVO> topSkills;
    private final List<TrendPointVO> applicationTrend;
}
