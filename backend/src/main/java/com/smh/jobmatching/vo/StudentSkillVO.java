package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class StudentSkillVO {

    private final Long id;
    private final Long skillId;
    private final String skillName;
    private final String category;
    private final Integer proficiency;
    private final BigDecimal yearsExperience;
    private final String source;
}
