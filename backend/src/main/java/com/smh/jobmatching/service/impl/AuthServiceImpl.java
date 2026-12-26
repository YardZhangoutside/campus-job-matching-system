package com.smh.jobmatching.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.exception.BusinessException;
import com.smh.jobmatching.dto.LoginRequest;
import com.smh.jobmatching.dto.RegisterRequest;
import com.smh.jobmatching.entity.SysRole;
import com.smh.jobmatching.entity.SysUser;
import com.smh.jobmatching.entity.SysUserRole;
import com.smh.jobmatching.mapper.SysRoleMapper;
import com.smh.jobmatching.mapper.SysUserMapper;
import com.smh.jobmatching.mapper.SysUserRoleMapper;
import com.smh.jobmatching.security.LoginUser;
import com.smh.jobmatching.service.AuthService;
import com.smh.jobmatching.service.RedisCacheService;
import com.smh.jobmatching.utils.JwtUtils;
import com.smh.jobmatching.vo.LoginResponse;
import com.smh.jobmatching.vo.UserInfoVO;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 用户注册、登录和当前用户信息查询。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_ENTERPRISE = "ENTERPRISE";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisCacheService cacheService;

    public AuthServiceImpl(
            SysUserMapper userMapper,
            SysRoleMapper roleMapper,
            SysUserRoleMapper userRoleMapper,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils,
            RedisCacheService cacheService
    ) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional
    public UserInfoVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        String roleCode = request.getRoleCode().trim().toUpperCase(Locale.ROOT);
        if (!ROLE_STUDENT.equals(roleCode) && !ROLE_ENTERPRISE.equals(roleCode)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的注册角色");
        }

        if (userMapper.exists(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)
        )) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }

        String phone = normalizeText(request.getPhone());
        if (phone != null && userMapper.exists(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, phone)
        )) {
            throw new BusinessException(ErrorCode.CONFLICT, "手机号已被注册");
        }

        String email = normalizeText(request.getEmail());
        if (email != null && userMapper.exists(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getEmail, email)
        )) {
            throw new BusinessException(ErrorCode.CONFLICT, "邮箱已被注册");
        }

        SysRole role = roleMapper.selectOne(
                Wrappers.<SysRole>lambdaQuery()
                        .eq(SysRole::getRoleCode, roleCode)
                        .eq(SysRole::getStatus, 1)
        );
        if (role == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "注册角色不存在或已停用");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName().trim());
        user.setPhone(phone);
        user.setEmail(email);
        user.setStatus(1);
        user.setDeleted(0);
        userMapper.insert(user);

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);
        cacheService.delete("statistics:overview");

        return toUserInfo(user, role);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername().trim();
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            username,
                            request.getPassword()
                    )
            );
        } catch (AuthenticationException exception) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }

        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        SysUser user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户不存在");
        }

        SysRole role = findPrimaryRole(user.getId());
        if (role == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "用户角色不可用");
        }

        userMapper.update(
                null,
                Wrappers.<SysUser>lambdaUpdate()
                        .eq(SysUser::getId, user.getId())
                        .set(SysUser::getLastLoginAt, LocalDateTime.now())
        );

        String token = jwtUtils.generateToken(
                user.getId(),
                user.getUsername(),
                role.getRoleCode()
        );

        return new LoginResponse(
                token,
                "Bearer",
                jwtUtils.getExpirationMs(),
                toUserInfo(user, role)
        );
    }

    @Override
    public UserInfoVO getCurrentUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户不存在或登录已失效");
        }
        SysRole role = findPrimaryRole(userId);
        if (role == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "用户角色不可用");
        }
        return toUserInfo(user, role);
    }

    private SysRole findPrimaryRole(Long userId) {
        return userRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId)
                )
                .stream()
                .map(SysUserRole::getRoleId)
                .toList()
                .stream()
                .map(roleMapper::selectById)
                .filter(item -> item != null && Integer.valueOf(1).equals(item.getStatus()))
                .findFirst()
                .orElse(null);
    }

    private UserInfoVO toUserInfo(SysUser user, SysRole role) {
        return new UserInfoVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getPhone(),
                user.getEmail(),
                user.getAvatarUrl(),
                role.getRoleCode(),
                role.getRoleName()
        );
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
