package com.smh.jobmatching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class JobPostRequest {

    @NotBlank(message = "岗位名称不能为空")
    @Size(max = 150, message = "岗位名称不能超过150个字符")
    private String title;

    @NotBlank(message = "岗位类别不能为空")
    @Size(max = 100, message = "岗位类别不能超过100个字符")
    private String category;

    @NotBlank(message = "工作城市不能为空")
    @Size(max = 50, message = "工作城市不能超过50个字符")
    private String city;

    @Size(max = 50, message = "工作区域不能超过50个字符")
    private String district;

    @Min(value = 0, message = "最低薪资不能小于0")
    private Integer salaryMin;

    @Min(value = 0, message = "最高薪资不能小于0")
    private Integer salaryMax;

    @Min(value = 12, message = "薪资月数不能少于12")
    @Max(value = 24, message = "薪资月数不能超过24")
    private Integer salaryMonths;

    @Size(max = 30, message = "学历要求不能超过30个字符")
    private String educationReq;

    @Size(max = 255, message = "专业要求不能超过255个字符")
    private String majorReq;

    @Min(value = 0, message = "最低经验年限不能小于0")
    @Max(value = 50, message = "最低经验年限不能超过50")
    private Integer experienceMin;

    @Min(value = 0, message = "最高经验年限不能小于0")
    @Max(value = 50, message = "最高经验年限不能超过50")
    private Integer experienceMax;

    @NotBlank(message = "岗位职责不能为空")
    @Size(max = 10000, message = "岗位职责不能超过10000个字符")
    private String description;

    @Size(max = 10000, message = "任职要求不能超过10000个字符")
    private String requirement;

    @Size(max = 1000, message = "福利待遇不能超过1000个字符")
    private String benefits;

    @Min(value = 1, message = "招聘人数至少为1人")
    @Max(value = 1000, message = "招聘人数不能超过1000人")
    private Integer headcount;

    private LocalDateTime expiredAt;

    private List<@Valid JobSkillRequest> skills;
}
