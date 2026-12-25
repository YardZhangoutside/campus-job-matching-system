package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class JobSkillVO {

    private final Long skillId;
    private final String skillName;
    private final String category;
    private final Integer requiredLevel;
    private final BigDecimal weight;
}
