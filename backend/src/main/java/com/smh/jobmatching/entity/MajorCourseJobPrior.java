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
 * 专业、课程、岗位与技能的冷启动映射实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("major_course_job_prior")
public class MajorCourseJobPrior {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String major;

    private String courseName;

    private String jobCategory;

    private Long skillId;

    private BigDecimal weight;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
