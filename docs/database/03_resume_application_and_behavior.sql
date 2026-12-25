-- 简历、收藏、投递、浏览记录、能力测评与冷启动映射表
-- 执行前应已导入 01_user_and_rbac.sql、02_profile_skill_and_job.sql

USE campus_job_matching;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS resume (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '简历主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    resume_name VARCHAR(100) NOT NULL COMMENT '简历名称',
    file_name VARCHAR(255) NULL COMMENT '上传文件原始名称',
    file_url VARCHAR(500) NULL COMMENT '简历文件存储地址',
    parsed_text LONGTEXT NULL COMMENT '解析后的简历纯文本',
    education_experience LONGTEXT NULL COMMENT '教育经历',
    project_experience LONGTEXT NULL COMMENT '项目经历',
    work_experience LONGTEXT NULL COMMENT '实习或工作经历',
    certificates LONGTEXT NULL COMMENT '证书与获奖情况',
    self_evaluation LONGTEXT NULL COMMENT '自我评价',
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认简历：1是，0否',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_resume_student_id (student_id),
    KEY idx_resume_student_default (student_id, is_default),
    KEY idx_resume_deleted (deleted),
    CONSTRAINT fk_resume_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生简历表';

CREATE TABLE IF NOT EXISTS job_favorite (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    job_id BIGINT NOT NULL COMMENT '岗位主键',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_favorite_pair (student_id, job_id),
    KEY idx_job_favorite_job_id (job_id),
    KEY idx_job_favorite_created_at (created_at),
    CONSTRAINT fk_job_favorite_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_job_favorite_job
        FOREIGN KEY (job_id) REFERENCES job_post (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生岗位收藏表';

CREATE TABLE IF NOT EXISTS job_application (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '投递主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    job_id BIGINT NOT NULL COMMENT '岗位主键',
    resume_id BIGINT NOT NULL COMMENT '使用的简历主键',
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED'
        COMMENT '投递状态：SUBMITTED、VIEWED、SCREENING、INTERVIEW、OFFER、REJECTED、WITHDRAWN',
    cover_letter TEXT NULL COMMENT '求职附言',
    enterprise_remark VARCHAR(500) NULL COMMENT '企业处理意见',
    interview_at DATETIME NULL COMMENT '面试时间',
    source VARCHAR(20) NOT NULL DEFAULT 'SEARCH'
        COMMENT '投递来源：SEARCH、RECOMMEND、DIRECT',
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投递时间',
    viewed_at DATETIME NULL COMMENT '企业查看时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_application_student_job (student_id, job_id),
    KEY idx_job_application_job_id (job_id),
    KEY idx_job_application_resume_id (resume_id),
    KEY idx_job_application_status (status),
    KEY idx_job_application_submitted_at (submitted_at),
    CONSTRAINT fk_job_application_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_job_application_job
        FOREIGN KEY (job_id) REFERENCES job_post (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_job_application_resume
        FOREIGN KEY (resume_id) REFERENCES resume (id)
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='岗位投递与流程跟踪表';

CREATE TABLE IF NOT EXISTS job_view_history (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '浏览记录主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    job_id BIGINT NOT NULL COMMENT '岗位主键',
    source VARCHAR(20) NOT NULL DEFAULT 'DIRECT'
        COMMENT '访问来源：SEARCH、RECOMMEND、DIRECT',
    view_duration_seconds INT NOT NULL DEFAULT 0 COMMENT '停留时长（秒）',
    viewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '浏览时间',
    PRIMARY KEY (id),
    KEY idx_job_view_history_student_time (student_id, viewed_at),
    KEY idx_job_view_history_job_id (job_id),
    CONSTRAINT fk_job_view_history_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_job_view_history_job
        FOREIGN KEY (job_id) REFERENCES job_post (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生岗位浏览行为表';

CREATE TABLE IF NOT EXISTS ability_assessment (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '能力测评主键',
    student_id BIGINT NOT NULL COMMENT '学生用户主键',
    assessment_type VARCHAR(50) NOT NULL DEFAULT 'COMPREHENSIVE'
        COMMENT '测评类型：COMPREHENSIVE、TECHNICAL、CAREER_INTEREST',
    total_score DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT '测评总分',
    level VARCHAR(30) NULL COMMENT '测评等级',
    detail JSON NULL COMMENT '各维度得分与答题明细',
    assessed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '测评时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_ability_assessment_student_time (student_id, assessed_at),
    KEY idx_ability_assessment_type (assessment_type),
    CONSTRAINT fk_ability_assessment_student
        FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='学生能力测评表';

CREATE TABLE IF NOT EXISTS major_course_job_prior (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '冷启动映射主键',
    major VARCHAR(100) NOT NULL COMMENT '专业名称',
    course_name VARCHAR(150) NOT NULL COMMENT '课程名称',
    job_category VARCHAR(100) NOT NULL COMMENT '岗位类别',
    skill_id BIGINT NOT NULL COMMENT '关联技能标签主键',
    weight DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '先验权重',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_job_prior (major, course_name, job_category, skill_id),
    KEY idx_course_job_prior_major_job (major, job_category),
    KEY idx_course_job_prior_skill_id (skill_id),
    CONSTRAINT fk_course_job_prior_skill
        FOREIGN KEY (skill_id) REFERENCES skill_tag (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='专业课程岗位冷启动映射表';

-- 面向软件开发岗位的初始冷启动映射示例
INSERT IGNORE INTO major_course_job_prior
    (major, course_name, job_category, skill_id, weight)
VALUES
    ('计算机科学与技术', 'Java程序设计', '后端开发', 1, 1.00),
    ('计算机科学与技术', 'Web应用开发', '后端开发', 2, 1.00),
    ('计算机科学与技术', '数据库原理', '后端开发', 5, 0.90),
    ('计算机科学与技术', '数据结构', '后端开发', 21, 0.80),
    ('计算机科学与技术', 'Web前端开发', '前端开发', 7, 0.90),
    ('计算机科学与技术', 'Web前端开发', '前端开发', 8, 0.80),
    ('软件工程', 'Java程序设计', '后端开发', 1, 1.00),
    ('软件工程', '软件工程与项目管理', '后端开发', 15, 0.70),
    ('软件工程', '数据库原理', '后端开发', 5, 0.90),
    ('软件工程', 'Web前端开发', '前端开发', 7, 0.90);
