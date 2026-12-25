-- 学生画像、企业画像、技能标签与岗位数据表
-- 执行前应已导入 01_user_and_rbac.sql

USE campus_job_matching;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS student_profile (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '学生画像主键',
    user_id BIGINT NOT NULL COMMENT '关联用户主键',
    student_no VARCHAR(30) NOT NULL COMMENT '学号',
    college VARCHAR(100) NULL COMMENT '学院',
    major VARCHAR(100) NOT NULL COMMENT '专业',
    grade VARCHAR(20) NULL COMMENT '年级',
    graduation_year SMALLINT NULL COMMENT '毕业年份',
    current_city VARCHAR(50) NULL COMMENT '当前城市',
    expected_city VARCHAR(50) NULL COMMENT '期望城市',
    expected_position VARCHAR(100) NULL COMMENT '期望岗位',
    expected_salary_min INT NULL COMMENT '期望最低月薪',
    expected_salary_max INT NULL COMMENT '期望最高月薪',
    self_introduction TEXT NULL COMMENT '自我介绍与求职意向',
    profile_completeness TINYINT NOT NULL DEFAULT 0 COMMENT '画像完整度，范围0-100',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_profile_user_id (user_id),
    UNIQUE KEY uk_student_profile_student_no (student_no),
    KEY idx_student_profile_major (major),
    KEY idx_student_profile_expected_city (expected_city),
    KEY idx_student_profile_expected_position (expected_position),
    CONSTRAINT fk_student_profile_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生画像表';

CREATE TABLE IF NOT EXISTS company_profile (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '企业画像主键',
    user_id BIGINT NOT NULL COMMENT '关联招聘人员用户主键',
    company_name VARCHAR(150) NOT NULL COMMENT '企业名称',
    company_short_name VARCHAR(100) NULL COMMENT '企业简称',
    unified_social_credit_code VARCHAR(30) NULL COMMENT '统一社会信用代码',
    contact_person VARCHAR(50) NULL COMMENT '招聘联系人',
    contact_phone VARCHAR(20) NULL COMMENT '联系电话',
    industry VARCHAR(100) NULL COMMENT '所属行业',
    company_size VARCHAR(50) NULL COMMENT '企业规模',
    city VARCHAR(50) NULL COMMENT '所在城市',
    address VARCHAR(255) NULL COMMENT '企业地址',
    website VARCHAR(255) NULL COMMENT '企业网站',
    description TEXT NULL COMMENT '企业介绍',
    audit_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT '审核状态：PENDING、APPROVED、REJECTED',
    audit_remark VARCHAR(500) NULL COMMENT '审核意见',
    audited_by BIGINT NULL COMMENT '审核管理员用户主键',
    audited_at DATETIME NULL COMMENT '审核时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_company_profile_user_id (user_id),
    UNIQUE KEY uk_company_profile_credit_code (unified_social_credit_code),
    KEY idx_company_profile_name (company_name),
    KEY idx_company_profile_city (city),
    KEY idx_company_profile_audit_status (audit_status),
    CONSTRAINT fk_company_profile_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_company_profile_auditor
        FOREIGN KEY (audited_by) REFERENCES sys_user (id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='企业画像表';

CREATE TABLE IF NOT EXISTS skill_tag (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '技能标签主键',
    skill_name VARCHAR(80) NOT NULL COMMENT '技能名称',
    category VARCHAR(30) NOT NULL COMMENT '技能分类',
    aliases VARCHAR(500) NULL COMMENT '别名，多个别名用英文逗号分隔',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_skill_tag_name (skill_name),
    KEY idx_skill_tag_category (category),
    KEY idx_skill_tag_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='技能标签字典表';

CREATE TABLE IF NOT EXISTS student_skill (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    skill_id BIGINT NOT NULL COMMENT '技能标签主键',
    proficiency TINYINT NOT NULL DEFAULT 1 COMMENT '熟练度，范围1-5',
    years_experience DECIMAL(3,1) NOT NULL DEFAULT 0.0 COMMENT '使用年限',
    source VARCHAR(30) NOT NULL DEFAULT 'PROFILE'
        COMMENT '技能来源：PROFILE、RESUME、ASSESSMENT、BEHAVIOR',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_skill_pair (student_id, skill_id),
    KEY idx_student_skill_skill_id (skill_id),
    CONSTRAINT fk_student_skill_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_student_skill_tag
        FOREIGN KEY (skill_id) REFERENCES skill_tag (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生技能关联表';

CREATE TABLE IF NOT EXISTS job_post (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '岗位主键',
    company_id BIGINT NOT NULL COMMENT '企业画像主键',
    title VARCHAR(150) NOT NULL COMMENT '岗位名称',
    category VARCHAR(100) NOT NULL COMMENT '岗位类别',
    city VARCHAR(50) NOT NULL COMMENT '工作城市',
    district VARCHAR(50) NULL COMMENT '工作区域',
    salary_min INT NULL COMMENT '最低月薪',
    salary_max INT NULL COMMENT '最高月薪',
    salary_months TINYINT NOT NULL DEFAULT 12 COMMENT '一年薪资月数',
    education_req VARCHAR(30) NULL COMMENT '学历要求',
    major_req VARCHAR(255) NULL COMMENT '专业要求',
    experience_min TINYINT NULL COMMENT '最低工作经验年限',
    experience_max TINYINT NULL COMMENT '最高工作经验年限',
    description LONGTEXT NOT NULL COMMENT '岗位职责',
    requirement LONGTEXT NULL COMMENT '任职要求',
    benefits VARCHAR(1000) NULL COMMENT '福利待遇',
    headcount INT NOT NULL DEFAULT 1 COMMENT '招聘人数',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT '岗位状态：DRAFT、PENDING、APPROVED、REJECTED、ONLINE、OFFLINE、CLOSED',
    audit_remark VARCHAR(500) NULL COMMENT '审核意见',
    published_at DATETIME NULL COMMENT '发布时间',
    expired_at DATETIME NULL COMMENT '截止时间',
    view_count INT NOT NULL DEFAULT 0 COMMENT '浏览次数',
    favorite_count INT NOT NULL DEFAULT 0 COMMENT '收藏次数',
    application_count INT NOT NULL DEFAULT 0 COMMENT '投递次数',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_job_post_company_id (company_id),
    KEY idx_job_post_category (category),
    KEY idx_job_post_city (city),
    KEY idx_job_post_status (status),
    KEY idx_job_post_published_at (published_at),
    KEY idx_job_post_deleted (deleted),
    CONSTRAINT fk_job_post_company
        FOREIGN KEY (company_id) REFERENCES company_profile (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='招聘岗位表';

CREATE TABLE IF NOT EXISTS job_skill (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键',
    job_id BIGINT NOT NULL COMMENT '岗位主键',
    skill_id BIGINT NOT NULL COMMENT '技能标签主键',
    required_level TINYINT NOT NULL DEFAULT 3 COMMENT '要求熟练度，范围1-5',
    weight DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '匹配权重',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_skill_pair (job_id, skill_id),
    KEY idx_job_skill_skill_id (skill_id),
    CONSTRAINT fk_job_skill_job
        FOREIGN KEY (job_id) REFERENCES job_post (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_job_skill_tag
        FOREIGN KEY (skill_id) REFERENCES skill_tag (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='岗位技能要求关联表';

-- 初始技能标签
INSERT IGNORE INTO skill_tag
    (id, skill_name, category, aliases)
VALUES
    (1, 'Java', 'LANGUAGE', 'JavaSE,JavaEE'),
    (2, 'Spring Boot', 'FRAMEWORK', 'SpringBoot,Spring Boot 3'),
    (3, 'Spring Security', 'FRAMEWORK', 'Security'),
    (4, 'MyBatis-Plus', 'FRAMEWORK', 'MyBatisPlus,MP'),
    (5, 'MySQL', 'DATABASE', 'MySQL8'),
    (6, 'Redis', 'DATABASE', 'Redis缓存'),
    (7, 'Vue 3', 'FRONTEND', 'Vue,Vue3'),
    (8, 'JavaScript', 'LANGUAGE', 'JS,ES6'),
    (9, 'TypeScript', 'LANGUAGE', 'TS'),
    (10, 'Element Plus', 'FRONTEND', 'ElementPlus,ElementUI'),
    (11, 'Maven', 'TOOL', 'Apache Maven'),
    (12, 'Git', 'TOOL', '版本控制'),
    (13, 'Linux', 'TOOL', 'Linux基础'),
    (14, 'Docker', 'TOOL', '容器'),
    (15, 'RESTful API', 'ENGINEERING', 'REST,接口设计'),
    (16, 'HTML/CSS', 'FRONTEND', 'HTML,CSS'),
    (17, 'ECharts', 'FRONTEND', '数据可视化'),
    (18, 'JWT', 'ENGINEERING', 'JSON Web Token'),
    (19, 'Nginx', 'TOOL', '反向代理'),
    (20, 'Python', 'LANGUAGE', 'Python3'),
    (21, '数据结构与算法', 'FOUNDATION', '算法,数据结构'),
    (22, '数据库设计', 'FOUNDATION', 'SQL,数据库建模');
