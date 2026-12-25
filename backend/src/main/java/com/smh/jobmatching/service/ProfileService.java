package com.smh.jobmatching.service;

import com.smh.jobmatching.dto.CompanyProfileRequest;
import com.smh.jobmatching.dto.StudentProfileRequest;
import com.smh.jobmatching.entity.CompanyProfile;
import com.smh.jobmatching.entity.StudentProfile;

public interface ProfileService {

    StudentProfile getStudentProfile(Long userId);

    StudentProfile saveStudentProfile(Long userId, StudentProfileRequest request);

    CompanyProfile getCompanyProfile(Long userId);

    CompanyProfile saveCompanyProfile(Long userId, CompanyProfileRequest request);
}
