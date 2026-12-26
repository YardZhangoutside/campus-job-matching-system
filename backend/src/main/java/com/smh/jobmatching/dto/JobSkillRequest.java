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
public class JobSkillRequest {

    @NotNull(message = "技能ID不能为空")
    private Long skillId;

    @NotNull(message = "技能要求等级不能为空")
    @Min(value = 1, message = "技能要求等级范围为1到5")
    @Max(value = 5, message = "技能要求等级范围为1到5")
    private Integer requiredLevel;

    @DecimalMin(value = "0.01", message = "技能权重必须大于0")
    @DecimalMax(value = "100.00", message = "技能权重不能超过100")
    private BigDecimal weight;
}
