package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生画像实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("student_profile")
public class StudentProfile {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String studentNo;

    private String college;

    private String major;

    private String grade;

    private Integer graduationYear;

    private String currentCity;

    private String expectedCity;

    private String expectedPosition;

    private Integer expectedSalaryMin;

    private Integer expectedSalaryMax;

    private String selfIntroduction;

    private Integer profileCompleteness;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
