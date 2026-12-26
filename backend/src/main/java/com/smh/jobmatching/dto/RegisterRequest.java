package com.smh.jobmatching.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 30, message = "用户名长度必须为4到30个字符")
    @Pattern(
            regexp = "^[a-zA-Z0-9_]+$",
            message = "用户名只能包含字母、数字和下划线"
    )
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度必须为6到64个字符")
    private String password;

    @NotBlank(message = "姓名或联系人姓名不能为空")
    @Size(max = 50, message = "姓名不能超过50个字符")
    private String realName;

    @Pattern(
            regexp = "^1\\d{10}$",
            message = "手机号格式不正确"
    )
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱不能超过100个字符")
    private String email;

    @NotBlank(message = "用户角色不能为空")
    @Pattern(
            regexp = "STUDENT|ENTERPRISE",
            message = "注册角色只能是 STUDENT 或 ENTERPRISE"
    )
    private String roleCode;
}
