package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserInfoVO {

    private final Long id;
    private final String username;
    private final String realName;
    private final String phone;
    private final String email;
    private final String avatarUrl;
    private final String roleCode;
    private final String roleName;
}
