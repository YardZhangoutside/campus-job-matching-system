package com.smh.jobmatching.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class StudentSkillRequest {

    @NotNull(message = "技能ID不能为空")
    private Long skillId;

    @NotNull(message = "熟练度不能为空")
    @Min(value = 1, message = "熟练度范围为1到5")
    @Max(value = 5, message = "熟练度范围为1到5")
    private Integer proficiency;

    @DecimalMin(value = "0.0", message = "使用年限不能小于0")
    @DecimalMax(value = "50.0", message = "使用年限不能超过50年")
    private BigDecimal yearsExperience;
}
