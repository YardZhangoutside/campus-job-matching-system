package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.CompanyProfileRequest;
import com.smh.jobmatching.dto.StudentProfileRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.StudentProfile;
import com.smh.jobmatching.mapper.CompanyProfileMapper;
import com.smh.jobmatching.mapper.StudentProfileMapper;
import com.smh.jobmatching.service.ProfileService;
import com.smh.jobmatching.service.RedisCacheService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 学生画像与企业画像服务。
 */
@Service
public class ProfileServiceImpl implements ProfileService {

    private final StudentProfileMapper studentProfileMapper;
    private final CompanyProfileMapper companyProfileMapper;
    private final RedisCacheService cacheService;

    public ProfileServiceImpl(
            StudentProfileMapper studentProfileMapper,
            CompanyProfileMapper companyProfileMapper,
            RedisCacheService cacheService
    ) {
        this.studentProfileMapper = studentProfileMapper;
        this.companyProfileMapper = companyProfileMapper;
        this.cacheService = cacheService;
    }

    @Override
    public StudentProfile getStudentProfile(Long userId) {
        return studentProfileMapper.selectOne(
                Wrappers.<StudentProfile>lambdaQuery()
                        .eq(StudentProfile::getUserId, userId)
        );
    }

    @Override
    @Transactional
    public StudentProfile saveStudentProfile(
            Long userId,
            StudentProfileRequest request
    ) {
        validateSalary(request.getExpectedSalaryMin(), request.getExpectedSalaryMax());

        String studentNo = request.getStudentNo().trim();
        StudentProfile profile = getStudentProfile(userId);
        StudentProfile sameStudentNo = studentProfileMapper.selectOne(
                Wrappers.<StudentProfile>lambdaQuery()
                        .eq(StudentProfile::getStudentNo, studentNo)
        );
        if (
                sameStudentNo != null
                        && !sameStudentNo.getUserId().equals(userId)
        ) {
            throw new BusinessException(ErrorCode.CONFLICT, "该学号已被其他账号使用");
        }

        boolean isNew = profile == null;
        if (isNew) {
            profile = new StudentProfile();
            profile.setUserId(userId);
        }

        profile.setStudentNo(studentNo);
        profile.setCollege(normalizeText(request.getCollege()));
        profile.setMajor(request.getMajor().trim());
        profile.setGrade(normalizeText(request.getGrade()));
        profile.setGraduationYear(request.getGraduationYear());
        profile.setCurrentCity(normalizeText(request.getCurrentCity()));
        profile.setExpectedCity(normalizeText(request.getExpectedCity()));
        profile.setExpectedPosition(normalizeText(request.getExpectedPosition()));
        profile.setExpectedSalaryMin(request.getExpectedSalaryMin());
        profile.setExpectedSalaryMax(request.getExpectedSalaryMax());
        profile.setSelfIntroduction(normalizeText(request.getSelfIntroduction()));
        profile.setProfileCompleteness(calculateCompleteness(profile));

        if (isNew) {
            studentProfileMapper.insert(profile);
        } else {
            studentProfileMapper.updateById(profile);
        }
        cacheService.deleteByPattern("recommendation:" + userId + ":*");
        return studentProfileMapper.selectById(profile.getId());
    }

    @Override
    public CompanyProfile getCompanyProfile(Long userId) {
        return companyProfileMapper.selectOne(
                Wrappers.<CompanyProfile>lambdaQuery()
                        .eq(CompanyProfile::getUserId, userId)
        );
    }

    @Override
    @Transactional
    public CompanyProfile saveCompanyProfile(
            Long userId,
            CompanyProfileRequest request
    ) {
        String creditCode = normalizeText(request.getUnifiedSocialCreditCode());
        if (creditCode != null) {
            CompanyProfile sameCreditCode = companyProfileMapper.selectOne(
                    Wrappers.<CompanyProfile>lambdaQuery()
                            .eq(
                                    CompanyProfile::getUnifiedSocialCreditCode,
                                    creditCode
                            )
            );
            if (
                    sameCreditCode != null
                            && !sameCreditCode.getUserId().equals(userId)
            ) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "该统一社会信用代码已被其他账号使用"
                );
            }
        }

        CompanyProfile profile = getCompanyProfile(userId);
        boolean isNew = profile == null;
        if (isNew) {
            profile = new CompanyProfile();
            profile.setUserId(userId);
            profile.setAuditStatus("PENDING");
        }

        profile.setCompanyName(request.getCompanyName().trim());
        profile.setCompanyShortName(normalizeText(request.getCompanyShortName()));
        profile.setUnifiedSocialCreditCode(creditCode);
        profile.setContactPerson(normalizeText(request.getContactPerson()));
        profile.setContactPhone(normalizeText(request.getContactPhone()));
        profile.setIndustry(normalizeText(request.getIndustry()));
        profile.setCompanySize(normalizeText(request.getCompanySize()));
        profile.setCity(normalizeText(request.getCity()));
        profile.setAddress(normalizeText(request.getAddress()));
        profile.setWebsite(normalizeText(request.getWebsite()));
        profile.setDescription(normalizeText(request.getDescription()));

        if (isNew) {
            companyProfileMapper.insert(profile);
        } else {
            companyProfileMapper.updateById(profile);
        }
        cacheService.deleteByPattern("job:detail:*");
        cacheService.delete("statistics:overview");
        return companyProfileMapper.selectById(profile.getId());
    }

    private void validateSalary(Integer salaryMin, Integer salaryMax) {
        if (salaryMin != null && salaryMax != null && salaryMin > salaryMax) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "最低期望薪资不能高于最高期望薪资"
            );
        }
    }

    private int calculateCompleteness(StudentProfile profile) {
        int score = 0;
        if (hasText(profile.getStudentNo())) {
            score += 15;
        }
        if (hasText(profile.getCollege())) {
            score += 10;
        }
        if (hasText(profile.getMajor())) {
            score += 15;
        }
        if (hasText(profile.getGrade())) {
            score += 5;
        }
        if (profile.getGraduationYear() != null) {
            score += 5;
        }
        if (hasText(profile.getCurrentCity())) {
            score += 5;
        }
        if (hasText(profile.getExpectedCity())) {
            score += 10;
        }
        if (hasText(profile.getExpectedPosition())) {
            score += 10;
        }
        if (
                profile.getExpectedSalaryMin() != null
                        || profile.getExpectedSalaryMax() != null
        ) {
            score += 10;
        }
        if (hasText(profile.getSelfIntroduction())) {
            score += 15;
        }
        return score;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
