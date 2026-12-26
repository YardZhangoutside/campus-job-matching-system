package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.PageResult;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.ApplicationCreateRequest;
import com.smh.jobmatching.dto.ApplicationStatusRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.JobApplication;
import com.smh.jobmatching.entity.JobPost;
import com.smh.jobmatching.entity.Resume;
import com.smh.jobmatching.entity.StudentProfile;
import com.smh.jobmatching.entity.SysUser;
import com.smh.jobmatching.enums.JobApplicationStatus;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.JobApplicationMapper;
import com.smh.jobmatching.mapper.JobPostMapper;
import com.smh.jobmatching.mapper.ResumeMapper;
import com.smh.jobmatching.mapper.StudentProfileMapper;
import com.smh.jobmatching.mapper.SysUserMapper;
import com.smh.jobmatching.service.JobApplicationService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.vo.JobApplicationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学生岗位投递及企业招聘流程处理服务。
 */
@Service
public class JobApplicationServiceImpl implements JobApplicationService {

    private static final String STATUS_ONLINE = "ONLINE";

    private final JobApplicationMapper applicationMapper;
    private final JobPostMapper jobPostMapper;
    private final ResumeMapper resumeMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final SysUserMapper userMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final RedisCacheService cacheService;

    public JobApplicationServiceImpl(
            JobApplicationMapper applicationMapper,
            JobPostMapper jobPostMapper,
            ResumeMapper resumeMapper,
            CompanyProfileMapper companyProfileMapper,
            SysUserMapper userMapper,
            StudentProfileMapper studentProfileMapper,
            RedisCacheService cacheService
    ) {
        this.applicationMapper = applicationMapper;
        this.jobPostMapper = jobPostMapper;
        this.resumeMapper = resumeMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.userMapper = userMapper;
        this.studentProfileMapper = studentProfileMapper;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional
    public JobApplicationVO apply(Long studentId, ApplicationCreateRequest request) {
        JobPost job = requireAvailableJob(request.getJobId());
        Resume resume = resumeMapper.selectOne(
                Wrappers.<Resume>lambdaQuery()
                        .eq(Resume::getId, request.getResumeId())
                        .eq(Resume::getStudentId, studentId)
        );
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "简历不存在");
        }

        JobApplication existing = applicationMapper.selectOne(
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getStudentId, studentId)
                        .eq(JobApplication::getJobId, job.getId())
        );
        String source = normalizeText(request.getSource());
        if (existing != null) {
            JobApplicationStatus current =
                    JobApplicationStatus.from(existing.getStatus());
            if (current != JobApplicationStatus.WITHDRAWN) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "你已经投递过该岗位"
                );
            }
            LocalDateTime now = LocalDateTime.now();
            applicationMapper.update(
                    null,
                    Wrappers.<JobApplication>lambdaUpdate()
                            .eq(JobApplication::getId, existing.getId())
                            .set(JobApplication::getResumeId, resume.getId())
                            .set(
                                    JobApplication::getCoverLetter,
                                    normalizeText(request.getCoverLetter())
                            )
                            .set(
                                    JobApplication::getSource,
                                    source == null ? "SEARCH" : source
                            )
                            .set(
                                    JobApplication::getStatus,
                                    JobApplicationStatus.SUBMITTED.name()
                            )
                            .set(JobApplication::getSubmittedAt, now)
                            .set(JobApplication::getViewedAt, null)
                            .set(JobApplication::getEnterpriseRemark, null)
                            .set(JobApplication::getInterviewAt, null)
            );
            incrementApplicationCount(job.getId());
            evictApplicationCaches(studentId, job.getId());
            return toVOs(List.of(applicationMapper.selectById(existing.getId())))
                    .get(0);
        }

        JobApplication application = new JobApplication();
        application.setStudentId(studentId);
        application.setJobId(job.getId());
        application.setResumeId(resume.getId());
        application.setStatus(JobApplicationStatus.SUBMITTED.name());
        application.setCoverLetter(normalizeText(request.getCoverLetter()));
        application.setSource(source == null ? "SEARCH" : source);
        applicationMapper.insert(application);
        incrementApplicationCount(job.getId());
        evictApplicationCaches(studentId, job.getId());

        return toVOs(List.of(applicationMapper.selectById(application.getId())))
                .get(0);
    }

    @Override
    public PageResult<JobApplicationVO> listStudentApplications(
            Long studentId,
            long current,
            long size,
            String status
    ) {
        String normalizedStatus = normalizeStatus(status);
        Page<JobApplication> page = Page.of(current, size);
        Page<JobApplication> result = applicationMapper.selectPage(
                page,
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getStudentId, studentId)
                        .eq(
                                normalizedStatus != null,
                                JobApplication::getStatus,
                                normalizedStatus
                        )
                        .orderByDesc(JobApplication::getSubmittedAt)
                        .orderByDesc(JobApplication::getId)
        );
        return toPageResult(result);
    }

    @Override
    public JobApplicationVO getStudentApplication(
            Long studentId,
            Long applicationId
    ) {
        JobApplication application = requireStudentApplication(
                studentId,
                applicationId
        );
        return toVOs(List.of(application)).get(0);
    }

    @Override
    @Transactional
    public void withdrawApplication(Long studentId, Long applicationId) {
        JobApplication application = requireStudentApplication(
                studentId,
                applicationId
        );
        JobApplicationStatus current =
                JobApplicationStatus.from(application.getStatus());
        if (current == JobApplicationStatus.WITHDRAWN) {
            return;
        }
        if (current == JobApplicationStatus.OFFER || current.isTerminal()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "当前投递状态不允许撤回"
            );
        }

        applicationMapper.update(
                null,
                Wrappers.<JobApplication>lambdaUpdate()
                        .eq(JobApplication::getId, applicationId)
                        .set(
                                JobApplication::getStatus,
                                JobApplicationStatus.WITHDRAWN.name()
                        )
        );
        jobPostMapper.update(
                null,
                Wrappers.<JobPost>lambdaUpdate()
                        .eq(JobPost::getId, application.getJobId())
                        .setSql(
                                "application_count = GREATEST(application_count - 1, 0)"
                        )
        );
        evictApplicationCaches(studentId, application.getJobId());
    }

    @Override
    public PageResult<JobApplicationVO> listEnterpriseApplications(
            Long companyUserId,
            long current,
            long size,
            String status,
            Long jobId
    ) {
        CompanyProfile company = requireCompanyProfile(companyUserId);
        List<Long> ownedJobIds = jobPostMapper.selectList(
                        Wrappers.<JobPost>lambdaQuery()
                                .eq(JobPost::getCompanyId, company.getId())
                )
                .stream()
                .map(JobPost::getId)
                .toList();
        if (ownedJobIds.isEmpty()) {
            return PageResult.of(current, size, 0, 0, List.of());
        }
        if (jobId != null && !ownedJobIds.contains(jobId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看该岗位投递");
        }

        List<Long> queryJobIds = jobId == null ? ownedJobIds : List.of(jobId);
        String normalizedStatus = normalizeStatus(status);
        Page<JobApplication> page = Page.of(current, size);
        Page<JobApplication> result = applicationMapper.selectPage(
                page,
                Wrappers.<JobApplication>lambdaQuery()
                        .in(JobApplication::getJobId, queryJobIds)
                        .eq(
                                normalizedStatus != null,
                                JobApplication::getStatus,
                                normalizedStatus
                        )
                        .orderByDesc(JobApplication::getSubmittedAt)
                        .orderByDesc(JobApplication::getId)
        );
        return toPageResult(result);
    }

    @Override
    @Transactional
    public JobApplicationVO getEnterpriseApplication(
            Long companyUserId,
            Long applicationId
    ) {
        JobApplication application = requireEnterpriseApplication(
                companyUserId,
                applicationId
        );
        if (
                JobApplicationStatus.SUBMITTED.name()
                        .equals(application.getStatus())
        ) {
            applicationMapper.update(
                    null,
                    Wrappers.<JobApplication>lambdaUpdate()
                            .eq(JobApplication::getId, applicationId)
                            .set(
                                    JobApplication::getStatus,
                                    JobApplicationStatus.VIEWED.name()
                            )
                            .set(JobApplication::getViewedAt, LocalDateTime.now())
            );
            application = applicationMapper.selectById(applicationId);
            evictApplicationCaches(
                    application.getStudentId(),
                    application.getJobId()
            );
        }
        return toVOs(List.of(application)).get(0);
    }

    @Override
    @Transactional
    public JobApplicationVO updateApplicationStatus(
            Long companyUserId,
            Long applicationId,
            ApplicationStatusRequest request
    ) {
        JobApplication application = requireEnterpriseApplication(
                companyUserId,
                applicationId
        );
        JobApplicationStatus current =
                JobApplicationStatus.from(application.getStatus());
        JobApplicationStatus target;
        try {
            target = JobApplicationStatus.from(request.getStatus());
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "投递状态不合法");
        }
        if (!current.canTransitionTo(target)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "不能从" + current.name() + "变更为" + target.name()
            );
        }
        if (
                target == JobApplicationStatus.INTERVIEW
                        && request.getInterviewAt() == null
        ) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "安排面试时必须填写面试时间"
            );
        }
        if (
                request.getInterviewAt() != null
                        && !request.getInterviewAt().isAfter(LocalDateTime.now())
        ) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "面试时间必须晚于当前时间"
            );
        }

        LocalDateTime interviewAt = request.getInterviewAt() == null
                ? application.getInterviewAt()
                : request.getInterviewAt();
        LocalDateTime viewedAt = application.getViewedAt() == null
                ? LocalDateTime.now()
                : application.getViewedAt();

        applicationMapper.update(
                null,
                Wrappers.<JobApplication>lambdaUpdate()
                        .eq(JobApplication::getId, applicationId)
                        .set(JobApplication::getStatus, target.name())
                        .set(
                                JobApplication::getEnterpriseRemark,
                                normalizeText(request.getRemark())
                        )
                        .set(JobApplication::getInterviewAt, interviewAt)
                        .set(JobApplication::getViewedAt, viewedAt)
        );
        evictApplicationCaches(
                application.getStudentId(),
                application.getJobId()
        );
        return toVOs(List.of(applicationMapper.selectById(applicationId))).get(0);
    }

    private JobPost requireAvailableJob(Long jobId) {
        JobPost job = jobPostMapper.selectById(jobId);
        if (job == null || !STATUS_ONLINE.equals(job.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在或已下线");
        }
        if (
                job.getExpiredAt() != null
                        && !job.getExpiredAt().isAfter(LocalDateTime.now())
        ) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位已过期");
        }
        return job;
    }

    private CompanyProfile requireCompanyProfile(Long userId) {
        CompanyProfile profile = companyProfileMapper.selectOne(
                Wrappers.<CompanyProfile>lambdaQuery()
                        .eq(CompanyProfile::getUserId, userId)
        );
        if (profile == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "请先完善企业画像"
            );
        }
        return profile;
    }

    private JobApplication requireStudentApplication(
            Long studentId,
            Long applicationId
    ) {
        JobApplication application = applicationMapper.selectOne(
                Wrappers.<JobApplication>lambdaQuery()
                        .eq(JobApplication::getId, applicationId)
                        .eq(JobApplication::getStudentId, studentId)
        );
        if (application == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "投递记录不存在");
        }
        return application;
    }

    private JobApplication requireEnterpriseApplication(
            Long companyUserId,
            Long applicationId
    ) {
        JobApplication application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "投递记录不存在");
        }
        CompanyProfile company = requireCompanyProfile(companyUserId);
        JobPost job = jobPostMapper.selectById(application.getJobId());
        if (job == null || !company.getId().equals(job.getCompanyId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权处理该投递");
        }
        return application;
    }

    private void incrementApplicationCount(Long jobId) {
        jobPostMapper.update(
                null,
                Wrappers.<JobPost>lambdaUpdate()
                        .eq(JobPost::getId, jobId)
                        .setSql("application_count = application_count + 1")
        );
    }

    private void evictApplicationCaches(Long studentId, Long jobId) {
        cacheService.deleteByPattern("recommendation:" + studentId + ":*");
        cacheService.delete("job:detail:" + jobId);
        cacheService.delete("statistics:overview");
    }

    private PageResult<JobApplicationVO> toPageResult(Page<JobApplication> page) {
        return PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getPages(),
                toVOs(page.getRecords())
        );
    }

    private List<JobApplicationVO> toVOs(List<JobApplication> applications) {
        if (applications.isEmpty()) {
            return List.of();
        }

        List<Long> jobIds = applications.stream()
                .map(JobApplication::getJobId)
                .distinct()
                .toList();
        Map<Long, JobPost> jobMap = jobPostMapper.selectBatchIds(jobIds)
                .stream()
                .collect(Collectors.toMap(JobPost::getId, Function.identity()));

        List<Long> companyIds = jobMap.values().stream()
                .map(JobPost::getCompanyId)
                .distinct()
                .toList();
        Map<Long, CompanyProfile> companyMap = companyIds.isEmpty()
                ? Map.of()
                : companyProfileMapper.selectBatchIds(companyIds)
                        .stream()
                        .collect(Collectors.toMap(CompanyProfile::getId, Function.identity()));

        List<Long> resumeIds = applications.stream()
                .map(JobApplication::getResumeId)
                .distinct()
                .toList();
        Map<Long, Resume> resumeMap = resumeIds.isEmpty()
                ? Map.of()
                : resumeMapper.selectBatchIds(resumeIds)
                        .stream()
                        .collect(Collectors.toMap(Resume::getId, Function.identity()));

        List<Long> studentIds = applications.stream()
                .map(JobApplication::getStudentId)
                .distinct()
                .toList();
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(studentIds)
                .stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        Map<Long, StudentProfile> profileMap = studentProfileMapper.selectList(
                        Wrappers.<StudentProfile>lambdaQuery()
                                .in(StudentProfile::getUserId, studentIds)
                )
                .stream()
                .collect(Collectors.toMap(StudentProfile::getUserId, Function.identity()));

        return applications.stream()
                .map(application -> toVO(
                        application,
                        jobMap.get(application.getJobId()),
                        companyMap,
                        resumeMap.get(application.getResumeId()),
                        userMap.get(application.getStudentId()),
                        profileMap.get(application.getStudentId())
                ))
                .toList();
    }

    private JobApplicationVO toVO(
            JobApplication application,
            JobPost job,
            Map<Long, CompanyProfile> companyMap,
            Resume resume,
            SysUser student,
            StudentProfile profile
    ) {
        CompanyProfile company = job == null
                ? null
                : companyMap.get(job.getCompanyId());
        return new JobApplicationVO(
                application.getId(),
                application.getJobId(),
                job == null ? null : job.getTitle(),
                company == null ? null : company.getCompanyName(),
                application.getStudentId(),
                student == null ? null : student.getUsername(),
                student == null ? null : student.getRealName(),
                student == null ? null : student.getPhone(),
                student == null ? null : student.getEmail(),
                profile == null ? null : profile.getCollege(),
                profile == null ? null : profile.getMajor(),
                application.getResumeId(),
                resume == null ? null : resume.getResumeName(),
                resume == null ? null : resume.getFileName(),
                resume == null ? null : resume.getFileUrl(),
                resume == null ? null : resume.getParsedText(),
                application.getStatus(),
                application.getCoverLetter(),
                application.getEnterpriseRemark(),
                application.getSource(),
                application.getSubmittedAt(),
                application.getViewedAt(),
                application.getInterviewAt(),
                application.getUpdatedAt()
        );
    }

    private String normalizeStatus(String status) {
        String normalized = normalizeText(status);
        if (normalized == null) {
            return null;
        }
        try {
            return JobApplicationStatus.from(normalized).name();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "投递状态筛选值不合法");
        }
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
