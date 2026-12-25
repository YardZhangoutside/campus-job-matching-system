package com.smh.jobmatching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class AssessmentSubmitRequest {

    @NotBlank(message = "测评类型不能为空")
    @Pattern(
            regexp = "COMPREHENSIVE|TECHNICAL|CAREER_INTEREST",
            message = "测评类型不合法"
    )
    private String assessmentType;

    private Map<String, BigDecimal> dimensionScores;
}
