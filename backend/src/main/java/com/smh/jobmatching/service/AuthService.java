package com.smh.jobmatching.service;

import com.smh.jobmatching.dto.LoginRequest;
import com.smh.jobmatching.dto.RegisterRequest;
import com.smh.jobmatching.vo.LoginResponse;
import com.smh.jobmatching.vo.UserInfoVO;

public interface AuthService {

    UserInfoVO register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    UserInfoVO getCurrentUser(Long userId);
}
