package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RecommendedJobVO {

    private JobSummaryVO job;
    private BigDecimal matchScore;
    private Map<String, BigDecimal> dimensionScores;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> reasons;
    private boolean coldStart;
    private boolean applied;
}
