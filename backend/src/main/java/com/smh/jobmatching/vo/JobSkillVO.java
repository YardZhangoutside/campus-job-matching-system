package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JobSkillVO {

    private Long skillId;
    private String skillName;
    private String category;
    private Integer requiredLevel;
    private BigDecimal weight;
}
