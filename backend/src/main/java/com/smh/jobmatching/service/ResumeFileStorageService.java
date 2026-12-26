package com.smh.jobmatching.service;

import com.smh.jobmatching.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

public interface ResumeFileStorageService {

    FileUploadVO storeResumeFile(Long studentId, MultipartFile file);
}
