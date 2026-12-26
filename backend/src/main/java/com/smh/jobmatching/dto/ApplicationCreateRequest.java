package com.smh.jobmatching.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ApplicationCreateRequest {

    @NotNull(message = "岗位ID不能为空")
    private Long jobId;

    @NotNull(message = "简历ID不能为空")
    private Long resumeId;

    @Size(max = 2000, message = "求职附言不能超过2000个字符")
    private String coverLetter;

    @Pattern(
            regexp = "SEARCH|RECOMMEND|DIRECT",
            message = "投递来源只能是 SEARCH、RECOMMEND 或 DIRECT"
    )
    private String source;
}
