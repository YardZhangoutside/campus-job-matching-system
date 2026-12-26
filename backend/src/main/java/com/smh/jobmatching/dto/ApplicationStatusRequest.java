package com.smh.jobmatching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ApplicationStatusRequest {

    @NotBlank(message = "投递状态不能为空")
    @Pattern(
            regexp = "VIEWED|SCREENING|INTERVIEW|OFFER|REJECTED",
            message = "投递状态不合法"
    )
    private String status;

    @Size(max = 500, message = "企业处理意见不能超过500个字符")
    private String remark;

    private LocalDateTime interviewAt;
}
