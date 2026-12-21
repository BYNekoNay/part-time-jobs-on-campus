# 高校勤工助学管理系统

面向高校学生、校属/校外雇佣单位与学校管理员的勤工助学全流程平台，覆盖「岗位发布与审核 → 报名/录取/确认 → 考勤与请假 → 工时确认与申诉 → 工资结算/发放/收款确认 → 信誉评价与仲裁 → 保证金与劳动纠纷」闭环。

- 后端：Spring Boot 3.3 · Java 17 · MyBatis-Plus · MySQL 8 · Redis · JWT · Flyway
- PC 端：Vue 3 · Vite 5 · Element Plus · Pinia · ECharts
- 移动端：uni-app（Vue 3，H5 / 小程序 / App）
- 版本：1.2.0

## 目录结构

```
backend/   Spring Boot 接口服务（Flyway 脚本位于 src/main/resources/db/migration）
web/       PC 管理/业务前端（学生、单位、管理员）
mobile/    uni-app 移动端（学生端完整功能 + 单位端核心功能）
deploy/    生产部署配置（Nginx HTTPS、systemd、日志轮转、环境变量模板、冒烟脚本）
docs/      需求/设计/测试/部署文档与 SQL 参考脚本
scripts/   手工冒烟脚本（凭据通过环境变量注入）
```

## 本地开发

### 1. 数据库

1. 准备 MySQL 8 与 Redis，创建空库 `work_study` 与开发账号（见 `deploy/db_init.sql`，口令自行替换）。
2. 表结构由 Flyway 在应用启动时自动执行 `backend/src/main/resources/db/migration/V1__init_schema.sql` 创建。
3. 如需演示/测试数据，参考 `docs/sql/seed.sql`（其中的密码为 `<BCRYPT_HASH>` 占位符，请用自己的 BCrypt 密文替换后再执行，仅限本地开发环境）。

### 2. 环境变量

所有敏感配置均通过环境变量注入，仓库不保存任何真实密钥或口令：

| 变量 | 说明 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | 默认 `prod`；本地开发显式设为 `dev` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | MySQL 连接（生产必填） |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | Redis 连接 |
| `JWT_SECRET` | HS256 密钥，至少 32 字节；生产必填，缺省直接启动失败 |
| `CORS_ALLOWED_ORIGINS` | 允许跨域的前端来源，逗号分隔；未配置时仅允许本机 5173 |

### 3. 启动

```bash
# 后端（本地开发示例）
cd backend
SPRING_PROFILES_ACTIVE=dev DB_USERNAME=work_dev DB_PASSWORD=你的密码 JWT_SECRET=至少32字节的随机串 mvn spring-boot:run

# PC 前端
cd web && npm install && npm run dev

# 移动端 H5
cd mobile && npm install && npm run dev:h5
```

## 质量门禁

```bash
cd backend && mvn test        # 后端单元测试（JWT、工资结算、保证金账本）
cd web && npm test && npm run build
cd mobile && npm test && npm run build:h5
```

CI 配置见 `.github/workflows/ci.yml`，push 到 `master`/`dev` 与 PR 时自动执行以上三组检查。

## 文档索引

- `docs/接口总表.md`：全部 93 个接口清单（随代码自动生成）
- `docs/部署与回滚手册.md`：生产部署、环境变量、数据库迁移与回滚步骤
- `docs/CHANGELOG.md`：版本变更记录
- `docs/01_可行性研究报告.md` ~ `docs/05_详细设计说明书.md`、`docs/业务流程文档.md`、`docs/测试用例文档.md` 等原始设计资料
- `docs/sql/schema.sql`：建表参考（与 Flyway V1 同步维护）
