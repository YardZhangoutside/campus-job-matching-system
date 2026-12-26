package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 技能标签字典实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("skill_tag")
public class SkillTag {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String skillName;

    private String category;

    private String aliases;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
