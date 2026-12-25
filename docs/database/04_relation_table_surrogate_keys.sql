-- 为现有联合主键关联表增加自增主键，适配 MyBatis-Plus
-- 仅需要对已经执行前三份脚本的旧数据库执行一次

USE campus_job_matching;

ALTER TABLE sys_user_role
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键' FIRST,
    ADD UNIQUE KEY uk_sys_user_role_id (id);
ALTER TABLE sys_user_role
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_sys_user_role_pair (user_id, role_id);
ALTER TABLE sys_user_role
    DROP INDEX uk_sys_user_role_id;

ALTER TABLE sys_role_permission
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键' FIRST,
    ADD UNIQUE KEY uk_sys_role_permission_id (id);
ALTER TABLE sys_role_permission
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_sys_role_permission_pair (role_id, permission_id);
ALTER TABLE sys_role_permission
    DROP INDEX uk_sys_role_permission_id;

ALTER TABLE student_skill
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键' FIRST,
    ADD UNIQUE KEY uk_student_skill_id (id);
ALTER TABLE student_skill
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_student_skill_pair (student_id, skill_id);
ALTER TABLE student_skill
    DROP INDEX uk_student_skill_id;

ALTER TABLE job_skill
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键' FIRST,
    ADD UNIQUE KEY uk_job_skill_id (id);
ALTER TABLE job_skill
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_job_skill_pair (job_id, skill_id);
ALTER TABLE job_skill
    DROP INDEX uk_job_skill_id;

ALTER TABLE job_favorite
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联主键' FIRST,
    ADD UNIQUE KEY uk_job_favorite_id (id);
ALTER TABLE job_favorite
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_job_favorite_pair (student_id, job_id);
ALTER TABLE job_favorite
    DROP INDEX uk_job_favorite_id;
