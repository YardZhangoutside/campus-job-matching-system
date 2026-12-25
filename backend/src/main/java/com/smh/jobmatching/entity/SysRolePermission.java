package com.smh.jobmatching.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 角色与权限关联实体。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("sys_role_permission")
public class SysRolePermission {

    private Long roleId;

    private Long permissionId;

    private LocalDateTime createdAt;
}
