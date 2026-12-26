package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.AssessmentSubmitRequest;
import com.smh.jobmatching.entity.AbilityAssessment;
import com.smh.jobmatching.mapper.AbilityAssessmentMapper;
import com.smh.jobmatching.service.AssessmentService;
import com.smh.jobmatching.service.RedisCacheService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生能力测评记录与分数计算服务。
 */
@Service
public class AssessmentServiceImpl implements AssessmentService {

    private final AbilityAssessmentMapper assessmentMapper;
    private final ObjectMapper objectMapper;
    private final RedisCacheService cacheService;

    public AssessmentServiceImpl(
            AbilityAssessmentMapper assessmentMapper,
            ObjectMapper objectMapper,
            RedisCacheService cacheService
    ) {
        this.assessmentMapper = assessmentMapper;
        this.objectMapper = objectMapper;
        this.cacheService = cacheService;
    }

    @Override
    public AbilityAssessment submitAssessment(
            Long studentId,
            AssessmentSubmitRequest request
    ) {
        Map<String, BigDecimal> scores = request.getDimensionScores();
        if (scores == null || scores.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "测评维度得分不能为空"
            );
        }

        Map<String, BigDecimal> normalizedScores = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> entry : scores.entrySet()) {
            String dimension = entry.getKey() == null ? "" : entry.getKey().trim();
            BigDecimal score = entry.getValue();
            if (dimension.isBlank()) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "测评维度名称不能为空"
                );
            }
            if (
                    score == null
                            || score.compareTo(BigDecimal.ZERO) < 0
                            || score.compareTo(new BigDecimal("100")) > 0
            ) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "测评维度得分必须在0到100之间"
                );
            }
            BigDecimal normalizedScore = score.setScale(2, RoundingMode.HALF_UP);
            normalizedScores.put(dimension, normalizedScore);
            total = total.add(normalizedScore);
        }

        BigDecimal average = total.divide(
                BigDecimal.valueOf(normalizedScores.size()),
                2,
                RoundingMode.HALF_UP
        );

        AbilityAssessment assessment = new AbilityAssessment();
        assessment.setStudentId(studentId);
        assessment.setAssessmentType(request.getAssessmentType().trim());
        assessment.setTotalScore(average);
        assessment.setLevel(resolveLevel(average));
        assessment.setDetail(toJson(normalizedScores));
        assessmentMapper.insert(assessment);
        cacheService.deleteByPattern("recommendation:" + studentId + ":*");
        return assessmentMapper.selectById(assessment.getId());
    }

    @Override
    public List<AbilityAssessment> listAssessments(Long studentId) {
        return assessmentMapper.selectList(
                Wrappers.<AbilityAssessment>lambdaQuery()
                        .eq(AbilityAssessment::getStudentId, studentId)
                        .orderByDesc(AbilityAssessment::getAssessedAt)
                        .orderByDesc(AbilityAssessment::getId)
        );
    }

    @Override
    public AbilityAssessment getLatestAssessment(Long studentId) {
        return assessmentMapper.selectOne(
                Wrappers.<AbilityAssessment>lambdaQuery()
                        .eq(AbilityAssessment::getStudentId, studentId)
                        .orderByDesc(AbilityAssessment::getAssessedAt)
                        .orderByDesc(AbilityAssessment::getId)
                        .last("LIMIT 1")
        );
    }

    private String resolveLevel(BigDecimal score) {
        if (score.compareTo(new BigDecimal("90")) >= 0) {
            return "EXCELLENT";
        }
        if (score.compareTo(new BigDecimal("80")) >= 0) {
            return "GOOD";
        }
        if (score.compareTo(new BigDecimal("70")) >= 0) {
            return "MEDIUM";
        }
        if (score.compareTo(new BigDecimal("60")) >= 0) {
            return "PASS";
        }
        return "NEEDS_IMPROVEMENT";
    }

    private String toJson(Map<String, BigDecimal> scores) {
        try {
            return objectMapper.writeValueAsString(scores);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    "测评明细序列化失败"
            );
        }
    }
}
