package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class JobSummaryVO {

    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final String companyShortName;
    private final String title;
    private final String category;
    private final String city;
    private final String district;
    private final Integer salaryMin;
    private final Integer salaryMax;
    private final Integer salaryMonths;
    private final String educationReq;
    private final Integer experienceMin;
    private final Integer experienceMax;
    private final Integer headcount;
    private final LocalDateTime publishedAt;
    private final Integer viewCount;
    private final List<JobSkillVO> skills;
}
