# 大学生智能求职管理与岗位匹配系统

本项目是面向高校学生的前后端分离求职平台，围绕学生、企业招聘人员和管理员三类用户，提供岗位发布、求职画像、技能匹配、投递流程、能力测评、可解释推荐和数据统计等功能。

系统采用 Spring Boot 3.5、MyBatis-Plus、MySQL 8、Redis、Vue 3、Element Plus 和 ECharts 实现。

## 技术栈

| 模块 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 3.5.16、Spring Security、JWT、MyBatis-Plus 3.5.19 |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis、StringRedisTemplate、Jackson JSON 序列化 |
| 前端 | Vue 3、Vite、Vue Router、Pinia、Axios、Element Plus、ECharts |
| 文件上传 | 本地受保护目录 `uploads/` |
| 构建工具 | Maven Wrapper、npm |

## 核心功能

### 学生端

- 注册、登录和 JWT 会话
- 学生求职画像与完整度计算
- 技能标签、熟练度和使用年限管理
- 多份简历、原始文件上传、在线预览和下载
- 岗位搜索、技能筛选、薪资筛选和分页排序
- 岗位收藏与取消收藏
- 岗位投递、重复投递校验和撤回投递
- 能力测评、历史成绩和维度得分
- 基于技能、专业、意向、行为和测评的可解释岗位推荐

### 企业端

- 企业画像与资质审核状态
- 岗位创建、编辑、技能要求与权重配置
- 企业岗位分页和状态筛选
- 查看候选人信息和简历
- 筛选、面试、录用、驳回等招聘流程管理

### 管理员端

- 用户、企业、岗位和投递概览
- 投递状态、岗位类别、技能需求和 14 天投递趋势图表
- 企业审核
- 岗位审核上线

## 项目结构

```text
campus-job-matching-system/
├─ backend/                 Spring Boot 后端
│  ├─ src/main/java/
│  ├─ src/main/resources/
│  └─ pom.xml
├─ frontend/                Vue 3 前端
│  ├─ src/api/
│  ├─ src/layouts/
│  ├─ src/router/
│  ├─ src/stores/
│  ├─ src/views/
│  └─ vite.config.js
├─ docs/database/           数据库建表与迁移脚本
├─ docker/                  MySQL 与 Redis 可选容器配置
├─ uploads/                 本地上传目录，不提交 Git
├─ .env.example             环境变量示例
└─ README.md
```

## 本地运行环境

- JDK 17
- Node.js 20.19+ 或 22.12+，本项目测试使用 Node.js 24
- npm 10+
- MySQL 8.0
- Redis 5+
- IDEA Ultimate 或命令行

## 数据库初始化

先创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS campus_job_matching
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;
```

全新安装时依次执行以下脚本：

```sql
USE campus_job_matching;
SOURCE D:/graduationproject/campus-job-matching-system/docs/database/01_user_and_rbac.sql;
SOURCE D:/graduationproject/campus-job-matching-system/docs/database/02_profile_skill_and_job.sql;
SOURCE D:/graduationproject/campus-job-matching-system/docs/database/03_resume_application_and_behavior.sql;
SOURCE D:/graduationproject/campus-job-matching-system/docs/database/05_seed_admin.sql;
```

`04_relation_table_surrogate_keys.sql` 和 `06_application_interview_fields.sql` 是旧版数据库升级迁移脚本。全新数据库执行上述 `01`、`02`、`03` 脚本后不需要再执行这两个迁移脚本。

管理员初始账号：

```text
用户名：admin
密码：Admin@123456
```

首次部署后应修改管理员密码。

## 后端启动

后端配置位于：

```text
backend/src/main/resources/application.properties
```

数据库密码不写入 Git。在 IDEA 的 `BackendApplication` 运行配置中添加环境变量：

```text
DB_PASSWORD=你的MySQL root密码
```

可选环境变量：

```text
DB_USERNAME=root
DB_URL=jdbc:mysql://localhost:3306/campus_job_matching?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
REDIS_HOST=localhost
REDIS_PORT=6379
JWT_SECRET=至少32字节的开发密钥
APP_UPLOAD_DIR=uploads
```

在 IDEA 中运行：

```text
BackendApplication
```

或使用 Maven Wrapper：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

后端默认地址：

```text
http://localhost:8080
```

## 前端启动

```powershell
cd frontend
npm install
npm run dev
```

前端默认地址：

```text
http://localhost:5173
```

`vite.config.js` 已将 `/api` 和 `/uploads` 代理到 `http://localhost:8080`。

## Redis 缓存

当前缓存内容：

| 缓存 | TTL |
|---|---|
| 技能字典 | 1 小时 |
| 岗位详情 | 5 分钟 |
| 学生推荐结果 | 10 分钟 |
| 管理员统计概览 | 45 秒 |

画像、技能、测评、浏览、收藏、投递、岗位更新和审核操作会自动清理相关缓存。Redis 不可用时，缓存层会记录警告并自动回退到数据库，不影响主业务执行。

## Docker 可选配置

`docker/docker-compose.yml` 提供 MySQL 和 Redis 容器配置。使用前请确认本机 `3306` 和 `6379` 端口没有被其他服务占用。

```powershell
cd docker
docker compose up -d
```

详细说明见 `docker/README.md`。

## 构建验证

后端：

```powershell
cd backend
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

前端：

```powershell
cd frontend
npm run build
```

## Git 协作

当前协作模型：

```text
main       稳定版本
develop    日常集成
feature/*  功能开发
```

提交信息示例：

```text
feat(backend): 新增功能
fix(frontend): 修复页面问题
docs: 更新项目文档
```

## 安全说明

- 不提交 `.env`、数据库密码、真实学生简历、教师签名和上传文件。
- JWT 密钥通过 `JWT_SECRET` 环境变量配置。
- 简历文件访问需要登录，上传目录已加入 `.gitignore`。
- 管理员默认密码仅用于本地初始化，部署前必须修改。
