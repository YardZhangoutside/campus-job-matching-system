package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatisticsVO {

    private long totalUsers;
    private long studentCount;
    private long enterpriseCount;
    private long companyCount;
    private long pendingCompanyCount;
    private long jobCount;
    private long onlineJobCount;
    private long pendingJobCount;
    private long resumeCount;
    private long favoriteCount;
    private long applicationCount;
    private List<NameValueVO> applicationStatus;
    private List<NameValueVO> jobsByCategory;
    private List<NameValueVO> jobsByCity;
    private List<NameValueVO> topSkills;
    private List<TrendPointVO> applicationTrend;
}
