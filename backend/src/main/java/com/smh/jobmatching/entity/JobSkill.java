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
 * 岗位技能要求关联实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("job_skill")
public class JobSkill {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long jobId;

    private Long skillId;

    private Integer requiredLevel;

    private BigDecimal weight;

    private LocalDateTime createdAt;
}
