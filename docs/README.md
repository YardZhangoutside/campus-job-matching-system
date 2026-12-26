# 项目文档

## 数据库脚本

| 脚本 | 用途 |
|---|---|
| `01_user_and_rbac.sql` | 用户、角色、权限及用户角色关联 |
| `02_profile_skill_and_job.sql` | 学生画像、企业画像、技能标签与岗位 |
| `03_resume_application_and_behavior.sql` | 简历、收藏、投递、浏览、测评与冷启动映射 |
| `04_relation_table_surrogate_keys.sql` | 旧版联合主键表的 MyBatis-Plus 主键迁移 |
| `05_seed_admin.sql` | 初始化管理员账号 |
| `06_application_interview_fields.sql` | 旧版投递表的企业处理意见与面试时间迁移 |

全新数据库依次执行 `01`、`02`、`03`、`05`。`04` 和 `06` 仅用于升级旧版数据库。

## 数据模型

系统共包含 17 张业务表，主要分为：

- 用户与 RBAC：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`
- 学生与企业画像：`student_profile`、`company_profile`
- 技能与岗位：`skill_tag`、`student_skill`、`job_post`、`job_skill`
- 求职流程：`resume`、`job_favorite`、`job_application`
- 行为与算法：`job_view_history`、`ability_assessment`、`major_course_job_prior`

## 文档约定

- 接口路径统一以 `/api` 开头。
- 上传文件访问路径统一以 `/uploads` 开头。
- 数据库表使用下划线命名，Java 实体使用驼峰命名。
- 所有角色权限通过 Spring Security 和 JWT 控制。
