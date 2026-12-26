package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生岗位浏览行为实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("job_view_history")
public class JobViewHistory {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long jobId;

    private String source;

    private Integer viewDurationSeconds;

    private LocalDateTime viewedAt;
}
