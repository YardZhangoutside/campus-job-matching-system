package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.service.SkillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 技能标签字典接口。
 */
@RestController
@RequestMapping("/api/skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public Result<List<SkillTag>> listSkills(
            @RequestParam(required = false) String category
    ) {
        return Result.success(skillService.listSkillTags(category));
    }
}
