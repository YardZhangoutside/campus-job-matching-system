package com.smh.jobmatching.vo;

import com.smh.jobmatching.entity.JobPost;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class JobPostVO {

    private final JobPost job;
    private final String companyName;
    private final List<JobSkillVO> skills;
}
