package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生岗位收藏关联实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("job_favorite")
public class JobFavorite {

    private Long studentId;

    private Long jobId;

    private LocalDateTime createdAt;
}
