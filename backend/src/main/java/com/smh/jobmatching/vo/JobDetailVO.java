package com.smh.jobmatching.vo;

import com.smh.jobmatching.entity.JobPost;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JobDetailVO {

    private JobPost job;
    private CompanyInfoVO company;
    private List<JobSkillVO> skills;
}
