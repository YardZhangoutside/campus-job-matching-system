package com.smh.jobmatching.service;

import com.smh.jobmatching.dto.StudentSkillRequest;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.vo.StudentSkillVO;

import java.util.List;

public interface SkillService {

    List<SkillTag> listSkillTags(String category);

    List<StudentSkillVO> getStudentSkills(Long studentId);

    List<StudentSkillVO> replaceStudentSkills(
            Long studentId,
            List<StudentSkillRequest> skills
    );
}
