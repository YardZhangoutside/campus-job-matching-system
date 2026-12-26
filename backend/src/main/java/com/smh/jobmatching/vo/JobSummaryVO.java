package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JobSummaryVO {

    private Long id;
    private Long companyId;
    private String companyName;
    private String companyShortName;
    private String title;
    private String category;
    private String city;
    private String district;
    private Integer salaryMin;
    private Integer salaryMax;
    private Integer salaryMonths;
    private String educationReq;
    private Integer experienceMin;
    private Integer experienceMax;
    private Integer headcount;
    private LocalDateTime publishedAt;
    private Integer viewCount;
    private List<JobSkillVO> skills;
}
