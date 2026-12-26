-- 用户与基于角色的访问控制（RBAC）基础表
-- 数据库：campus_job_matching

USE campus_job_matching;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username VARCHAR(50) NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt密码摘要',
    real_name VARCHAR(50) NULL COMMENT '真实姓名或联系人姓名',
    phone VARCHAR(20) NULL COMMENT '手机号',
    email VARCHAR(100) NULL COMMENT '电子邮箱',
    avatar_url VARCHAR(500) NULL COMMENT '头像地址',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1启用，0禁用',
    last_login_at DATETIME NULL COMMENT '最近登录时间',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    UNIQUE KEY uk_sys_user_phone (phone),
    UNIQUE KEY uk_sys_user_email (email),
    KEY idx_sys_user_status (status),
    KEY idx_sys_user_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='系统用户表';

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '角色主键',
    role_code VARCHAR(30) NOT NULL COMMENT '角色编码：STUDENT、ENTERPRISE、ADMIN',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    description VARCHAR(255) NULL COMMENT '角色说明',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='系统角色表';

CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '权限主键',
    permission_code VARCHAR(80) NOT NULL COMMENT '权限编码',
    permission_name VARCHAR(80) NOT NULL COMMENT '权限名称',
    resource VARCHAR(80) NULL COMMENT '资源模块',
    action VARCHAR(50) NULL COMMENT '操作类型',
    description VARCHAR(255) NULL COMMENT '权限说明',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_permission_code (permission_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='系统权限表';

CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键',
    user_id BIGINT NOT NULL COMMENT '用户主键',
    role_id BIGINT NOT NULL COMMENT '角色主键',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_role_pair (user_id, role_id),
    KEY idx_sys_user_role_role_id (role_id),
    CONSTRAINT fk_sys_user_role_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_sys_user_role_role
        FOREIGN KEY (role_id) REFERENCES sys_role (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户角色关联表';

CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键',
    role_id BIGINT NOT NULL COMMENT '角色主键',
    permission_id BIGINT NOT NULL COMMENT '权限主键',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_role_permission_pair (role_id, permission_id),
    KEY idx_sys_role_permission_permission_id (permission_id),
    CONSTRAINT fk_sys_role_permission_role
        FOREIGN KEY (role_id) REFERENCES sys_role (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_sys_role_permission_permission
        FOREIGN KEY (permission_id) REFERENCES sys_permission (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='角色权限关联表';

-- 初始角色
INSERT IGNORE INTO sys_role (id, role_code, role_name, description) VALUES
    (1, 'STUDENT', '学生', '维护个人画像与简历、浏览岗位、收藏岗位、投递并跟踪求职进度'),
    (2, 'ENTERPRISE', '企业招聘人员', '维护企业信息、发布岗位、查看投递并管理招聘流程'),
    (3, 'ADMIN', '系统管理员', '负责用户管理、企业与岗位审核、基础数据和就业数据管理');

-- 初始权限
INSERT IGNORE INTO sys_permission (id, permission_code, permission_name, resource, action) VALUES
    (1, 'PROFILE_MANAGE', '维护个人资料', 'profile', 'update'),
    (2, 'RESUME_MANAGE', '管理个人简历', 'resume', 'manage'),
    (3, 'ASSESSMENT_TAKE', '参加能力测评', 'assessment', 'create'),
    (4, 'JOB_PUBLISH', '发布岗位', 'job', 'create'),
    (5, 'APPLICATION_MANAGE', '管理岗位投递', 'application', 'manage'),
    (6, 'JOB_APPLY', '申请岗位', 'job', 'apply'),
    (7, 'USER_MANAGE', '管理用户', 'user', 'manage'),
    (8, 'COMPANY_AUDIT', '审核企业', 'company', 'audit'),
    (9, 'JOB_AUDIT', '审核岗位', 'job', 'audit'),
    (10, 'STATISTICS_VIEW', '查看统计数据', 'statistics', 'read');

-- 学生角色权限
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
    (1, 1),
    (1, 2),
    (1, 3),
    (1, 6);

-- 企业角色权限
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
    (2, 4),
    (2, 5);

-- 管理员角色权限
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
    (3, 7),
    (3, 8),
    (3, 9),
    (3, 10);
