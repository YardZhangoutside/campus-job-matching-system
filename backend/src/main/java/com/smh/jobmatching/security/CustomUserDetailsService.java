package com.smh.jobmatching.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smh.jobmatching.entity.SysRole;
import com.smh.jobmatching.entity.SysUser;
import com.smh.jobmatching.entity.SysUserRole;
import com.smh.jobmatching.mapper.SysRoleMapper;
import com.smh.jobmatching.mapper.SysUserMapper;
import com.smh.jobmatching.mapper.SysUserRoleMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 登录时从用户、用户角色和角色表加载认证信息。
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;

    public CustomUserDetailsService(
            SysUserMapper userMapper,
            SysUserRoleMapper userRoleMapper,
            SysRoleMapper roleMapper
    ) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)
        );
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        List<SysUserRole> userRoles = userRoleMapper.selectList(
                Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, user.getId())
        );
        List<Long> roleIds = userRoles.stream()
                .map(SysUserRole::getRoleId)
                .toList();
        if (roleIds.isEmpty()) {
            throw new UsernameNotFoundException("用户尚未分配角色");
        }

        SysRole role = roleMapper.selectBatchIds(roleIds)
                .stream()
                .filter(item -> Integer.valueOf(1).equals(item.getStatus()))
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("用户角色不可用"));

        return new LoginUser(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                role.getRoleCode(),
                Integer.valueOf(1).equals(user.getStatus())
        );
    }
}
