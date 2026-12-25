package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生简历实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("resume")
public class Resume {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private String resumeName;

    private String fileName;

    private String fileUrl;

    private String parsedText;

    private String educationExperience;

    private String projectExperience;

    private String workExperience;

    private String certificates;

    private String selfEvaluation;

    private Integer isDefault;

    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
