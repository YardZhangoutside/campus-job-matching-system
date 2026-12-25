package com.smh.jobmatching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResumeRequest {

    @NotBlank(message = "简历名称不能为空")
    @Size(max = 100, message = "简历名称不能超过100个字符")
    private String resumeName;

    @Size(max = 255, message = "文件名不能超过255个字符")
    private String fileName;

    @Size(max = 500, message = "文件地址不能超过500个字符")
    private String fileUrl;

    @Size(max = 50000, message = "解析文本不能超过50000个字符")
    private String parsedText;

    @Size(max = 10000, message = "教育经历不能超过10000个字符")
    private String educationExperience;

    @Size(max = 10000, message = "项目经历不能超过10000个字符")
    private String projectExperience;

    @Size(max = 10000, message = "工作经历不能超过10000个字符")
    private String workExperience;

    @Size(max = 5000, message = "证书与获奖情况不能超过5000个字符")
    private String certificates;

    @Size(max = 5000, message = "自我评价不能超过5000个字符")
    private String selfEvaluation;
}
