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
 * 招聘岗位实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("job_post")
public class JobPost {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long companyId;

    private String title;

    private String category;

    private String city;

    private String district;

    private Integer salaryMin;

    private Integer salaryMax;

    private Integer salaryMonths;

    private String educationReq;

    private String majorReq;

    private Integer experienceMin;

    private Integer experienceMax;

    private String description;

    private String requirement;

    private String benefits;

    private Integer headcount;

    private String status;

    private String auditRemark;

    private LocalDateTime publishedAt;

    private LocalDateTime expiredAt;

    private Integer viewCount;

    private Integer favoriteCount;

    private Integer applicationCount;

    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
