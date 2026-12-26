package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.entity.AbilityAssessment;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobApplication;
import com.smh.jobmatching.entity.JobFavorite;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.JobSkill;
import com.smh.jobmatching.entity.JobViewHistory;
import com.smh.jobmatching.entity.MajorCourseJobPrior;
import com.smh.jobmatching.entity.SkillTag;
import com.smh.jobmatching.entity.StudentProfile;
import com.smh.jobmatching.entity.StudentSkill;
import com.smh.jobmatching.mapper.AbilityAssessmentMapper;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobApplicationMapper;
import com.smh.jobmatching.mapper.JobFavoriteMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.JobSkillMapper;
import com.smh.jobmatching.mapper.JobViewHistoryMapper;
import com.smh.jobmatching.mapper.MajorCourseJobPriorMapper;
import com.smh.jobmatching.mapper.SkillTagMapper;
import com.smh.jobmatching.mapper.StudentProfileMapper;
import com.smh.jobmatching.mapper.StudentSkillMapper;
import com.smh.jobmatching.service.RecommendationService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.vo.JobSkillVO;
import com.smh.jobmatching.vo.JobSummaryVO;
import com.smh.jobmatching.vo.RecommendedJobVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 基于学生画像和岗位任务的双画像推荐服务。
 */
@Service
public class RecommendationServiceImpl implements RecommendationService {

    private static final String STATUS_ONLINE = "ONLINE";
    private static final BigDecimal SKILL_WEIGHT = new BigDecimal("0.45");
    private static final BigDecimal MAJOR_WEIGHT = new BigDecimal("0.15");
    private static final BigDecimal INTENTION_WEIGHT = new BigDecimal("0.20");
    private static final BigDecimal BEHAVIOR_WEIGHT = new BigDecimal("0.10");
    private static final BigDecimal ASSESSMENT_WEIGHT = new BigDecimal("0.10");

    private final StudentProfileMapper studentProfileMapper;
    private final StudentSkillMapper studentSkillMapper;
    private final AbilityAssessmentMapper assessmentMapper;
    private final JobPostMapper jobPostMapper;
    private final JobSkillMapper jobSkillMapper;
    private final SkillTagMapper skillTagMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final JobViewHistoryMapper viewHistoryMapper;
    private final JobFavoriteMapper favoriteMapper;
    private final JobApplicationMapper applicationMapper;
    private final MajorCourseJobPriorMapper priorMapper;
    private final RedisCacheService cacheService;

    public RecommendationServiceImpl(
            StudentProfileMapper studentProfileMapper,
            StudentSkillMapper studentSkillMapper,
            AbilityAssessmentMapper assessmentMapper,
            JobPostMapper jobPostMapper,
            JobSkillMapper jobSkillMapper,
            SkillTagMapper skillTagMapper,
            CompanyProfileMapper companyProfileMapper,
            JobViewHistoryMapper viewHistoryMapper,
            JobFavoriteMapper favoriteMapper,
            JobApplicationMapper applicationMapper,
            MajorCourseJobPriorMapper priorMapper,
            RedisCacheService cacheService
    ) {
        this.studentProfileMapper = studentProfileMapper;
        this.studentSkillMapper = studentSkillMapper;
        this.assessmentMapper = assessmentMapper;
        this.jobPostMapper = jobPostMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillTagMapper = skillTagMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.viewHistoryMapper = viewHistoryMapper;
        this.favoriteMapper = favoriteMapper;
        this.applicationMapper = applicationMapper;
        this.priorMapper = priorMapper;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<RecommendedJobVO> recommend(
            Long studentId,
            long current,
            long size,
            boolean includeApplied
    ) {
        String cacheKey = "recommendation:" + studentId + ":"
                + includeApplied + ":" + current + ":" + size;
        PageResult<RecommendedJobVO> cached = cacheService.get(
                cacheKey,
                new TypeReference<PageResult<RecommendedJobVO>>() {
                }
        );
        if (cached != null) {
            return cached;
        }
        PageResult<RecommendedJobVO> result = computeRecommendations(
                studentId,
                current,
                size,
                includeApplied
        );
        cacheService.set(cacheKey, result, Duration.ofMinutes(10));
        return result;
    }

    private PageResult<RecommendedJobVO> computeRecommendations(
            Long studentId,
            long current,
            long size,
            boolean includeApplied
    ) {
        StudentProfile profile = studentProfileMapper.selectOne(
                Wrappers.<StudentProfile>lambdaQuery()
                        .eq(StudentProfile::getUserId, studentId)
        );
        if (profile == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "请先完善学生画像后再获取推荐"
            );
        }

        LocalDateTime now = LocalDateTime.now();
        List<JobPost> candidateJobs = jobPostMapper.selectList(
                Wrappers.<JobPost>lambdaQuery()
                        .eq(JobPost::getStatus, STATUS_ONLINE)
                        .and(
                                wrapper -> wrapper
                                        .isNull(JobPost::getExpiredAt)
                                        .or()
                                        .gt(JobPost::getExpiredAt, now)
                        )
                        .orderByDesc(JobPost::getPublishedAt)
                        .orderByDesc(JobPost::getId)
                        .last("LIMIT 200")
        );
        if (candidateJobs.isEmpty()) {
            return PageResult.of(current, size, 0, 0, List.of());
        }

        List<JobApplication> studentApplications = applicationMapper.selectList(
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getStudentId, studentId)
        );
        Set<Long> appliedJobIds = studentApplications.stream()
                .map(JobApplication::getJobId)
                .collect(Collectors.toSet());
        if (!includeApplied && !appliedJobIds.isEmpty()) {
            candidateJobs = candidateJobs.stream()
                    .filter(job -> !appliedJobIds.contains(job.getId()))
                    .toList();
        }
        if (candidateJobs.isEmpty()) {
            return PageResult.of(current, size, 0, 0, List.of());
        }

        Map<Long, StudentSkill> studentSkillMap = studentSkillMapper.selectList(
                        Wrappers.<StudentSkill>lambdaQuery()
                                .eq(StudentSkill::getStudentId, studentId)
                )
                .stream()
                .collect(
                        Collectors.toMap(
                                StudentSkill::getSkillId,
                                Function.identity(),
                                (left, right) -> left
                        )
                );
        AbilityAssessment latestAssessment = assessmentMapper.selectOne(
                Wrappers.<AbilityAssessment>lambdaQuery()
                        .eq(AbilityAssessment::getStudentId, studentId)
                        .orderByDesc(AbilityAssessment::getAssessedAt)
                        .orderByDesc(AbilityAssessment::getId)
                        .last("LIMIT 1")
        );
        double assessmentScore = latestAssessment == null
                ? 0.5
                : clamp(latestAssessment.getTotalScore().doubleValue() / 100.0);

        List<Long> candidateIds = candidateJobs.stream()
                .map(JobPost::getId)
                .toList();
        Map<Long, List<JobSkill>> jobSkillMap = jobSkillMapper.selectList(
                        Wrappers.<JobSkill>lambdaQuery()
                                .in(JobSkill::getJobId, candidateIds)
                )
                .stream()
                .collect(Collectors.groupingBy(JobSkill::getJobId));
        Set<Long> skillIds = jobSkillMap.values()
                .stream()
                .flatMap(List::stream)
                .map(JobSkill::getSkillId)
                .collect(Collectors.toSet());
        Map<Long, SkillTag> skillTagMap = skillIds.isEmpty()
                ? Map.of()
                : skillTagMapper.selectBatchIds(skillIds)
                        .stream()
                        .collect(Collectors.toMap(SkillTag::getId, Function.identity()));

        Map<Long, CompanyProfile> companyMap = companyProfileMapper
                .selectBatchIds(
                        candidateJobs.stream()
                                .map(JobPost::getCompanyId)
                                .distinct()
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(CompanyProfile::getId, Function.identity()));

        BehaviorProfile behavior = buildBehaviorProfile(studentId);
        List<MajorCourseJobPrior> majorPriors = priorMapper.selectList(
                Wrappers.<MajorCourseJobPrior>lambdaQuery()
                        .eq(MajorCourseJobPrior::getMajor, profile.getMajor())
                        .eq(MajorCourseJobPrior::getStatus, 1)
        );

        List<RecommendedJobVO> ranked = new ArrayList<>();
        for (JobPost job : candidateJobs) {
            List<JobSkill> requiredSkills =
                    jobSkillMap.getOrDefault(job.getId(), List.of());
            SkillEvaluation skillEvaluation = evaluateSkills(
                    requiredSkills,
                    studentSkillMap,
                    skillTagMap
            );
            double majorScore = evaluateMajor(profile, job, majorPriors);
            double intentionScore = evaluateIntention(profile, job);
            boolean coldStart = behavior.coldStart();
            double behaviorScore = coldStart
                    ? evaluatePrior(profile, job, majorPriors, studentSkillMap)
                    : evaluateBehavior(job, behavior);

            BigDecimal matchScore = weightedScore(
                    skillEvaluation.score(),
                    majorScore,
                    intentionScore,
                    behaviorScore,
                    assessmentScore
            );
            Map<String, BigDecimal> dimensionScores = new LinkedHashMap<>();
            dimensionScores.put("skill", decimal(skillEvaluation.score()));
            dimensionScores.put("major", decimal(majorScore));
            dimensionScores.put("intention", decimal(intentionScore));
            dimensionScores.put("behavior", decimal(behaviorScore));
            dimensionScores.put("assessment", decimal(assessmentScore));

            List<JobSkillVO> skillVOs = requiredSkills.stream()
                    .filter(item -> skillTagMap.containsKey(item.getSkillId()))
                    .map(item -> {
                        SkillTag tag = skillTagMap.get(item.getSkillId());
                        return new JobSkillVO(
                                tag.getId(),
                                tag.getSkillName(),
                                tag.getCategory(),
                                item.getRequiredLevel(),
                                item.getWeight()
                        );
                    })
                    .toList();
            CompanyProfile company = companyMap.get(job.getCompanyId());
            JobSummaryVO summary = new JobSummaryVO(
                    job.getId(),
                    job.getCompanyId(),
                    company == null ? null : company.getCompanyName(),
                    company == null ? null : company.getCompanyShortName(),
                    job.getTitle(),
                    job.getCategory(),
                    job.getCity(),
                    job.getDistrict(),
                    job.getSalaryMin(),
                    job.getSalaryMax(),
                    job.getSalaryMonths(),
                    job.getEducationReq(),
                    job.getExperienceMin(),
                    job.getExperienceMax(),
                    job.getHeadcount(),
                    job.getPublishedAt(),
                    job.getViewCount(),
                    skillVOs
            );

            ranked.add(
                    new RecommendedJobVO(
                            summary,
                            matchScore,
                            dimensionScores,
                            skillEvaluation.matchedSkills(),
                            skillEvaluation.missingSkills(),
                            buildReasons(
                                    profile,
                                    job,
                                    skillEvaluation.score(),
                                    majorScore,
                                    intentionScore,
                                    behaviorScore,
                                    assessmentScore,
                                    coldStart
                            ),
                            coldStart,
                            appliedJobIds.contains(job.getId())
                    )
            );
        }

        ranked.sort(
                Comparator.comparing(RecommendedJobVO::getMatchScore)
                        .reversed()
                        .thenComparing(item -> item.getJob().getId())
        );
        long total = ranked.size();
        long pages = total == 0 ? 0 : (total + size - 1) / size;
        long fromIndex = (current - 1) * size;
        if (fromIndex >= total) {
            return PageResult.of(current, size, total, pages, List.of());
        }
        int toIndex = (int) Math.min(fromIndex + size, total);
        List<RecommendedJobVO> records = ranked.subList(
                (int) fromIndex,
                toIndex
        );
        return PageResult.of(current, size, total, pages, records);
    }

    private SkillEvaluation evaluateSkills(
            List<JobSkill> jobSkills,
            Map<Long, StudentSkill> studentSkillMap,
            Map<Long, SkillTag> skillTagMap
    ) {
        if (jobSkills.isEmpty()) {
            return new SkillEvaluation(0.5, List.of(), List.of());
        }

        double weightedSum = 0;
        double weightTotal = 0;
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (JobSkill jobSkill : jobSkills) {
            SkillTag tag = skillTagMap.get(jobSkill.getSkillId());
            if (tag == null) {
                continue;
            }
            double weight = jobSkill.getWeight() == null
                    ? 1.0
                    : Math.max(jobSkill.getWeight().doubleValue(), 0.01);
            StudentSkill studentSkill = studentSkillMap.get(jobSkill.getSkillId());
            double ratio = 0;
            if (studentSkill != null) {
                matched.add(tag.getSkillName());
                int studentLevel = studentSkill.getProficiency() == null
                        ? 1
                        : studentSkill.getProficiency();
                int requiredLevel = jobSkill.getRequiredLevel() == null
                        ? 1
                        : jobSkill.getRequiredLevel();
                ratio = clamp((double) studentLevel / requiredLevel);
            } else {
                missing.add(tag.getSkillName());
            }
            weightedSum += weight * ratio;
            weightTotal += weight;
        }
        double score = weightTotal == 0 ? 0.5 : clamp(weightedSum / weightTotal);
        matched.sort(String.CASE_INSENSITIVE_ORDER);
        missing.sort(String.CASE_INSENSITIVE_ORDER);
        return new SkillEvaluation(score, matched, missing);
    }

    private double evaluateMajor(
            StudentProfile profile,
            JobPost job,
            List<MajorCourseJobPrior> priors
    ) {
        String major = normalize(profile.getMajor());
        String majorReq = normalize(job.getMajorReq());
        if (major != null && majorReq != null) {
            if (
                    majorReq.toLowerCase(Locale.ROOT)
                            .contains(major.toLowerCase(Locale.ROOT))
                            || major.toLowerCase(Locale.ROOT)
                            .contains(majorReq.toLowerCase(Locale.ROOT))
            ) {
                return 1.0;
            }
        }
        boolean hasPrior = priors.stream()
                .anyMatch(item -> item.getJobCategory().equals(job.getCategory()));
        if (hasPrior) {
            return 0.85;
        }
        return majorReq == null || majorReq.isBlank() ? 0.5 : 0.0;
    }

    private double evaluateIntention(StudentProfile profile, JobPost job) {
        double cityScore = 0.5;
        String expectedCity = normalize(profile.getExpectedCity());
        String jobCity = normalize(job.getCity());
        if (expectedCity != null && jobCity != null) {
            cityScore = expectedCity.equalsIgnoreCase(jobCity) ? 1.0 : 0.0;
        }

        double positionScore = 0.5;
        String expectedPosition = normalize(profile.getExpectedPosition());
        if (expectedPosition != null) {
            String position = expectedPosition.toLowerCase(Locale.ROOT);
            String title = normalize(job.getTitle()).toLowerCase(Locale.ROOT);
            String category = normalize(job.getCategory()).toLowerCase(Locale.ROOT);
            positionScore = title.contains(position)
                    || category.contains(position)
                    || position.contains(category)
                    || position.contains("java") && title.contains("java")
                    ? 1.0
                    : 0.0;
        }
        return (cityScore * 0.5) + (positionScore * 0.5);
    }

    private BehaviorProfile buildBehaviorProfile(Long studentId) {
        Map<String, Double> categoryAffinity = new HashMap<>();
        Map<String, Double> cityAffinity = new HashMap<>();

        List<JobViewHistory> views = viewHistoryMapper.selectList(
                Wrappers.<JobViewHistory>lambdaQuery()
                        .eq(JobViewHistory::getStudentId, studentId)
        );
        List<JobFavorite> favorites = favoriteMapper.selectList(
                Wrappers.<JobFavorite>lambdaQuery()
                        .eq(JobFavorite::getStudentId, studentId)
        );
        List<JobApplication> applications = applicationMapper.selectList(
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getStudentId, studentId)
        );

        Set<Long> jobIds = new HashSet<>();
        views.forEach(item -> jobIds.add(item.getJobId()));
        favorites.forEach(item -> jobIds.add(item.getJobId()));
        applications.forEach(item -> jobIds.add(item.getJobId()));
        if (jobIds.isEmpty()) {
            return BehaviorProfile.empty();
        }

        Map<Long, JobPost> jobMap = jobPostMapper.selectBatchIds(jobIds)
                .stream()
                .collect(Collectors.toMap(JobPost::getId, Function.identity()));
        views.forEach(item -> addAffinity(jobMap.get(item.getJobId()), 1.0, categoryAffinity, cityAffinity));
        favorites.forEach(item -> addAffinity(jobMap.get(item.getJobId()), 3.0, categoryAffinity, cityAffinity));
        applications.forEach(item -> addAffinity(jobMap.get(item.getJobId()), 5.0, categoryAffinity, cityAffinity));
        return new BehaviorProfile(categoryAffinity, cityAffinity, false);
    }

    private void addAffinity(
            JobPost job,
            double weight,
            Map<String, Double> categoryAffinity,
            Map<String, Double> cityAffinity
    ) {
        if (job == null) {
            return;
        }
        if (job.getCategory() != null) {
            categoryAffinity.merge(job.getCategory(), weight, Double::sum);
        }
        if (job.getCity() != null) {
            cityAffinity.merge(job.getCity(), weight, Double::sum);
        }
    }

    private double evaluateBehavior(JobPost job, BehaviorProfile behavior) {
        double categoryMax = behavior.categoryAffinity().values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(1.0);
        double cityMax = behavior.cityAffinity().values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(1.0);
        double categoryScore = job.getCategory() == null
                ? 0
                : behavior.categoryAffinity().getOrDefault(job.getCategory(), 0.0)
                        / categoryMax;
        double cityScore = job.getCity() == null
                ? 0
                : behavior.cityAffinity().getOrDefault(job.getCity(), 0.0)
                        / cityMax;
        return clamp((categoryScore * 0.7) + (cityScore * 0.3));
    }

    private double evaluatePrior(
            StudentProfile profile,
            JobPost job,
            List<MajorCourseJobPrior> priors,
            Map<Long, StudentSkill> studentSkillMap
    ) {
        List<MajorCourseJobPrior> matchedPriors = priors.stream()
                .filter(item -> item.getJobCategory().equals(job.getCategory()))
                .toList();
        if (matchedPriors.isEmpty()) {
            return 0.5;
        }
        double weightSum = 0;
        double matchedWeight = 0;
        for (MajorCourseJobPrior prior : matchedPriors) {
            double weight = prior.getWeight() == null
                    ? 1.0
                    : prior.getWeight().doubleValue();
            weightSum += weight;
            if (studentSkillMap.containsKey(prior.getSkillId())) {
                matchedWeight += weight;
            }
        }
        return weightSum == 0 ? 0.5 : clamp(matchedWeight / weightSum);
    }

    private BigDecimal weightedScore(
            double skill,
            double major,
            double intention,
            double behavior,
            double assessment
    ) {
        double score =
                clamp(skill) * SKILL_WEIGHT.doubleValue()
                        + clamp(major) * MAJOR_WEIGHT.doubleValue()
                        + clamp(intention) * INTENTION_WEIGHT.doubleValue()
                        + clamp(behavior) * BEHAVIOR_WEIGHT.doubleValue()
                        + clamp(assessment) * ASSESSMENT_WEIGHT.doubleValue();
        return decimal(score).multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<String> buildReasons(
            StudentProfile profile,
            JobPost job,
            double skillScore,
            double majorScore,
            double intentionScore,
            double behaviorScore,
            double assessmentScore,
            boolean coldStart
    ) {
        List<String> reasons = new ArrayList<>();
        if (skillScore >= 0.8) {
            reasons.add("核心技能匹配度高");
        } else if (skillScore >= 0.5) {
            reasons.add("具备部分岗位技能基础");
        } else {
            reasons.add("技能要求存在一定差距");
        }
        if (
                profile.getExpectedCity() != null
                        && profile.getExpectedCity().equalsIgnoreCase(job.getCity())
        ) {
            reasons.add("工作城市符合求职期望");
        }
        if (majorScore >= 0.8) {
            reasons.add("专业背景与岗位方向匹配");
        }
        if (intentionScore >= 0.75) {
            reasons.add("岗位方向符合求职意向");
        }
        if (behaviorScore >= 0.6) {
            reasons.add(coldStart
                    ? "通过专业课程岗位先验完成冷启动推荐"
                    : "与历史浏览和投递偏好相近");
        }
        if (assessmentScore >= 0.8) {
            reasons.add("能力测评表现较好");
        }
        return reasons;
    }

    private BigDecimal decimal(double value) {
        return BigDecimal.valueOf(clamp(value))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record SkillEvaluation(
            double score,
            List<String> matchedSkills,
            List<String> missingSkills
    ) {
    }

    private record BehaviorProfile(
            Map<String, Double> categoryAffinity,
            Map<String, Double> cityAffinity,
            boolean coldStart
    ) {
        private static BehaviorProfile empty() {
            return new BehaviorProfile(Collections.emptyMap(), Collections.emptyMap(), true);
        }
    }
}
