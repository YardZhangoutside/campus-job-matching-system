package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生能力测评实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("ability_assessment")
public class AbilityAssessment {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private String assessmentType;

    private BigDecimal totalScore;

    private String level;

    private String detail;

    private LocalDateTime assessedAt;

    private LocalDateTime createdAt;
}
