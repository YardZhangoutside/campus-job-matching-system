package com.smh.jobmatching.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security 使用的登录用户主体。
 */
public class LoginUser implements UserDetails {

    private final Long userId;
    private final String username;
    @JsonIgnore
    private final String password;
    private final String roleCode;
    private final boolean enabled;
    private final List<GrantedAuthority> authorities;

    public LoginUser(
            Long userId,
            String username,
            String password,
            String roleCode,
            boolean enabled
    ) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.roleCode = roleCode;
        this.enabled = enabled;
        this.authorities = roleCode == null || roleCode.isBlank()
                ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + roleCode));
    }

    public static LoginUser fromJwt(Long userId, String username, String roleCode) {
        return new LoginUser(userId, username, null, roleCode, true);
    }

    public Long getUserId() {
        return userId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
