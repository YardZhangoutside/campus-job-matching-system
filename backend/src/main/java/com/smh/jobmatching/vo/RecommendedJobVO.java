package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
public class RecommendedJobVO {

    private final JobSummaryVO job;
    private final BigDecimal matchScore;
    private final Map<String, BigDecimal> dimensionScores;
    private final List<String> matchedSkills;
    private final List<String> missingSkills;
    private final List<String> reasons;
    private final boolean coldStart;
    private final boolean applied;
}
