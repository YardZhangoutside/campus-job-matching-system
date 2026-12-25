package com.smh.jobmatching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class StudentSkillBatchRequest {

    @NotNull(message = "技能列表不能为空")
    private List<@Valid StudentSkillRequest> skills;
}
