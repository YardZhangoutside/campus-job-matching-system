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
public class AuditRequest {

    @NotBlank(message = "审核结果不能为空")
    @Pattern(
            regexp = "APPROVED|REJECTED",
            message = "审核结果只能是 APPROVED 或 REJECTED"
    )
    private String status;

    @Size(max = 500, message = "审核意见不能超过500个字符")
    private String remark;
}
