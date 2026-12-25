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
 * 学生技能关联实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("student_skill")
public class StudentSkill {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long skillId;

    private Integer proficiency;

    private BigDecimal yearsExperience;

    private String source;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
