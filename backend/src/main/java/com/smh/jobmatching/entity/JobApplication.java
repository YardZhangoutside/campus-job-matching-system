package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 岗位投递与求职流程实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("job_application")
public class JobApplication {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long jobId;

    private Long resumeId;

    private String status;

    private String coverLetter;

    private String enterpriseRemark;

    private LocalDateTime interviewAt;

    private String source;

    private LocalDateTime submittedAt;

    private LocalDateTime viewedAt;

    private LocalDateTime updatedAt;
}
