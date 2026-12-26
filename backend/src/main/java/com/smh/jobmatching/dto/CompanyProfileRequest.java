package com.smh.jobmatching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CompanyProfileRequest {

    @NotBlank(message = "企业名称不能为空")
    @Size(max = 150, message = "企业名称不能超过150个字符")
    private String companyName;

    @Size(max = 100, message = "企业简称不能超过100个字符")
    private String companyShortName;

    @Size(max = 30, message = "统一社会信用代码不能超过30个字符")
    private String unifiedSocialCreditCode;

    @Size(max = 50, message = "联系人姓名不能超过50个字符")
    private String contactPerson;

    @Pattern(
            regexp = "^1\\d{10}$",
            message = "联系电话格式不正确"
    )
    private String contactPhone;

    @Size(max = 100, message = "所属行业不能超过100个字符")
    private String industry;

    @Size(max = 50, message = "企业规模不能超过50个字符")
    private String companySize;

    @Size(max = 50, message = "所在城市不能超过50个字符")
    private String city;

    @Size(max = 255, message = "企业地址不能超过255个字符")
    private String address;

    @Size(max = 255, message = "企业网站不能超过255个字符")
    private String website;

    @Size(max = 5000, message = "企业介绍不能超过5000个字符")
    private String description;
}
