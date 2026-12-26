package com.smh.jobmatching.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StudentProfileRequest {

    @NotBlank(message = "学号不能为空")
    @Size(max = 30, message = "学号不能超过30个字符")
    private String studentNo;

    @Size(max = 100, message = "学院名称不能超过100个字符")
    private String college;

    @NotBlank(message = "专业不能为空")
    @Size(max = 100, message = "专业名称不能超过100个字符")
    private String major;

    @Size(max = 20, message = "年级不能超过20个字符")
    private String grade;

    @Min(value = 2000, message = "毕业年份不正确")
    @Max(value = 2100, message = "毕业年份不正确")
    private Integer graduationYear;

    @Size(max = 50, message = "当前城市不能超过50个字符")
    private String currentCity;

    @Size(max = 50, message = "期望城市不能超过50个字符")
    private String expectedCity;

    @Size(max = 100, message = "期望岗位不能超过100个字符")
    private String expectedPosition;

    @Min(value = 0, message = "期望薪资不能小于0")
    private Integer expectedSalaryMin;

    @Min(value = 0, message = "期望薪资不能小于0")
    private Integer expectedSalaryMax;

    @Size(max = 3000, message = "自我介绍不能超过3000个字符")
    private String selfIntroduction;
}
