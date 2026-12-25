-- 为岗位投递表增加企业处理意见与面试时间
-- 仅需要对已经执行旧版 03_resume_application_and_behavior.sql 的数据库执行一次

USE campus_job_matching;

ALTER TABLE job_application
    ADD COLUMN enterprise_remark VARCHAR(500) NULL COMMENT '企业处理意见'
        AFTER cover_letter,
    ADD COLUMN interview_at DATETIME NULL COMMENT '面试时间'
        AFTER enterprise_remark;
