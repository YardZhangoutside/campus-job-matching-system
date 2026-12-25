package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 企业画像实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("company_profile")
public class CompanyProfile {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String companyName;

    private String companyShortName;

    private String unifiedSocialCreditCode;

    private String contactPerson;

    private String contactPhone;

    private String industry;

    private String companySize;

    private String city;

    private String address;

    private String website;

    private String description;

    private String auditStatus;

    private String auditRemark;

    private Long auditedBy;

    private LocalDateTime auditedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
