-- 初始化测试管理员账号
-- 用户名：admin
-- 初始密码：Admin@123456
-- 上线或公开仓库前应修改密码

USE campus_job_matching;

INSERT INTO sys_user (
    username,
    password_hash,
    real_name,
    status,
    deleted
)
SELECT
    'admin',
    '$2a$10$.OXbNcAwVB56ESKQG/H4UuJMyleLyZ0LtBEBROop/Ua6dEGo6JIhy',
    '系统管理员',
    1,
    0
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_user
    WHERE username = 'admin'
);

SET @admin_user_id = (
    SELECT id
    FROM sys_user
    WHERE username = 'admin'
    LIMIT 1
);

INSERT IGNORE INTO sys_user_role (user_id, role_id)
VALUES (@admin_user_id, 3);
