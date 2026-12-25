package com.smh.jobmatching.vo;

import com.smh.jobmatching.entity.JobPost;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class JobDetailVO {

    private final JobPost job;
    private final CompanyInfoVO company;
    private final List<JobSkillVO> skills;
}
