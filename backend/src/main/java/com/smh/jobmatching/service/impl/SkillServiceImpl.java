package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.StudentSkillRequest;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.entity.StudentSkill;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.mapper.StudentSkillMapper;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.service.SkillService;
import com.smh.jobmatching.vo.StudentSkillVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 技能字典与学生技能服务。
 */
@Service
public class SkillServiceImpl implements SkillService {

    private static final String SOURCE_PROFILE = "PROFILE";

    private final SkillTagMapper skillTagMapper;
    private final StudentSkillMapper studentSkillMapper;
    private final RedisCacheService cacheService;

    public SkillServiceImpl(
            SkillTagMapper skillTagMapper,
            StudentSkillMapper studentSkillMapper,
            RedisCacheService cacheService
    ) {
        this.skillTagMapper = skillTagMapper;
        this.studentSkillMapper = studentSkillMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<SkillTag> listSkillTags(String category) {
        String normalizedCategory = normalizeText(category);
        String cacheKey = "skills:list:"
                + (normalizedCategory == null ? "all" : normalizedCategory);
        List<SkillTag> cached = cacheService.get(
                cacheKey,
                new TypeReference<List<SkillTag>>() {
                }
        );
        if (cached != null) {
            return cached;
        }

        List<SkillTag> skills = skillTagMapper.selectList(
                Wrappers.<SkillTag>lambdaQuery()
                        .eq(SkillTag::getStatus, 1)
                        .eq(
                                normalizedCategory != null,
                                SkillTag::getCategory,
                                normalizedCategory
                        )
                        .orderByAsc(SkillTag::getCategory)
                        .orderByAsc(SkillTag::getId)
        );
        cacheService.set(cacheKey, skills, Duration.ofHours(1));
        return skills;
    }

    @Override
    public List<StudentSkillVO> getStudentSkills(Long studentId) {
        List<StudentSkill> studentSkills = studentSkillMapper.selectList(
                Wrappers.<StudentSkill>lambdaQuery()
                        .eq(StudentSkill::getStudentId, studentId)
        );
        if (studentSkills.isEmpty()) {
            return List.of();
        }

        List<Long> skillIds = studentSkills.stream()
                .map(StudentSkill::getSkillId)
                .toList();
        Map<Long, SkillTag> skillMap = skillTagMapper.selectBatchIds(skillIds)
                .stream()
                .collect(Collectors.toMap(SkillTag::getId, Function.identity()));

        return studentSkills.stream()
                .filter(item -> skillMap.containsKey(item.getSkillId()))
                .map(item -> toVO(item, skillMap.get(item.getSkillId())))
                .sorted(
                        Comparator.comparing(StudentSkillVO::getCategory)
                                .thenComparing(StudentSkillVO::getSkillName)
                )
                .toList();
    }

    @Override
    @Transactional
    public List<StudentSkillVO> replaceStudentSkills(
            Long studentId,
            List<StudentSkillRequest> requests
    ) {
        List<StudentSkillRequest> safeRequests =
                requests == null ? List.of() : requests;

        Set<Long> seenSkillIds = new HashSet<>();
        List<Long> skillIds = new ArrayList<>();
        for (StudentSkillRequest request : safeRequests) {
            if (!seenSkillIds.add(request.getSkillId())) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "技能列表中不能包含重复技能"
                );
            }
            skillIds.add(request.getSkillId());
        }

        if (!skillIds.isEmpty()) {
            long activeSkillCount = skillTagMapper.selectCount(
                    Wrappers.<SkillTag>lambdaQuery()
                            .in(SkillTag::getId, skillIds)
                            .eq(SkillTag::getStatus, 1)
            );
            if (activeSkillCount != skillIds.size()) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "技能列表包含不存在或已停用的技能"
                );
            }
        }

        studentSkillMapper.delete(
                Wrappers.<StudentSkill>lambdaQuery()
                        .eq(StudentSkill::getStudentId, studentId)
        );

        for (StudentSkillRequest request : safeRequests) {
            StudentSkill studentSkill = new StudentSkill();
            studentSkill.setStudentId(studentId);
            studentSkill.setSkillId(request.getSkillId());
            studentSkill.setProficiency(request.getProficiency());
            studentSkill.setYearsExperience(
                    request.getYearsExperience() == null
                            ? BigDecimal.ZERO
                            : request.getYearsExperience()
            );
            studentSkill.setSource(SOURCE_PROFILE);
            studentSkillMapper.insert(studentSkill);
        }

        cacheService.deleteByPattern("recommendation:" + studentId + ":*");
        return getStudentSkills(studentId);
    }

    private StudentSkillVO toVO(StudentSkill studentSkill, SkillTag skillTag) {
        return new StudentSkillVO(
                studentSkill.getId(),
                skillTag.getId(),
                skillTag.getSkillName(),
                skillTag.getCategory(),
                studentSkill.getProficiency(),
                studentSkill.getYearsExperience(),
                studentSkill.getSource()
        );
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
