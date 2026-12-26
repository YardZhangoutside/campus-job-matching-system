# Docker 可选环境

该目录用于快速启动 MySQL 和 Redis。项目默认连接：

```text
MySQL: localhost:3306
Redis: localhost:6379
```

启动前确认本机端口未被占用：

```powershell
cd D:\graduationproject\campus-job-matching-system\docker
docker compose up -d
```

查看容器状态：

```powershell
docker compose ps
```

查看日志：

```powershell
docker compose logs -f
```

停止容器：

```powershell
docker compose down
```

MySQL 容器首次启动时会自动执行：

```text
01_user_and_rbac.sql
02_profile_skill_and_job.sql
03_resume_application_and_behavior.sql
05_seed_admin.sql
```

默认管理员账号：

```text
用户名：admin
密码：Admin@123456
```

默认 MySQL root 密码由 `MYSQL_ROOT_PASSWORD` 控制，若未配置则使用：

```text
campus_job_root
```

删除数据卷会清空容器数据库：

```powershell
docker compose down -v
```

该操作不可恢复，仅在确定不需要容器数据时使用。
