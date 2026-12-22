# 高校勤工助学管理系统

面向高校学生、校属/校外雇佣单位与学校管理员的勤工助学全流程平台，覆盖「岗位发布与审核 → 报名/录取/确认 → 考勤与请假 → 工时确认与申诉 → 工资结算/发放/收款确认 → 信誉评价与仲裁 → 保证金与劳动纠纷」闭环。

- 后端：Spring Boot 3.3 · Java 17 · MyBatis-Plus · MySQL 8 · Redis · JWT · Flyway
- PC 端：Vue 3 · Vite 5 · Element Plus · Pinia · ECharts
- 移动端：uni-app（Vue 3，当前交付 H5；小程序/App 端未验证）
- 版本：1.5.0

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

1. 准备 MySQL 8 与 Redis，用 root 执行 `deploy/db_init.sql`（先将其中的 `<STRONG_PASSWORD>` 替换为自设强口令）创建空库 `work_study` 与最小权限账号 `work_app`。
2. 无需手工建表：应用启动时 Flyway 自动执行 `backend/src/main/resources/db/migration/V1__init_schema.sql`（空库全量建表 + 幂等 `IF NOT EXISTS`）与 `V2__upgrade_existing_schema.sql`（旧库基线到 V1 后仅执行 V2，条件补列不删数据）。
3. 可选演示数据（仅本地）：先按下方「启动」运行一次后端完成 `V1/V2` 迁移，再使用 `work_app` 账号导入 `docs/sql/seed.sql`：
   ```bash
   mysql -h127.0.0.1 -uwork_app -p work_study < docs/sql/seed.sql
   ```
   种子账号：管理员 `admin`、学生 `stu01/stu02/stu03`、单位 `lib01/lab01/corp01/office01`（待审核），演示口令统一为 `Campus@2026`（种子内已写入可登录的 BCrypt 密文，仅用于本地演示，生产环境请勿导入）。
4. 演示路径：种子已含各单位初始充值 500 与按公式扣减的发岗保证金（S 档 5%，见 seed.sql 第 9 节注释），可直接演示。用 `admin` 登录 → 「保证金管理」查看流水/按需充值 → 用 `lib01` 登录发布岗位（创建即按公式扣保证金）→ `admin` 审核通过 → `stu01` 报名 → `lib01` 审核（通过/拒绝）→ `stu01` 24 小时内确认录用 → 签到/签退 → `lib01` 确认工时 → 生成工资单并提交 → `admin` 审核并发放（填凭证编号）→ `stu01` 确认收款。
5. 重置演示数据（重导 seed）：seed 为固定主键的普通 INSERT，**同一库重复导入会主键冲突报错**（不会损坏已有数据）。答辩前想把相对日期/24h 确认截止刷新到当天，须先重建空库再导入：
   ```bash
   # 1) 停止后端，用 root 重建空库（work_app 账号与库级授权保留，无需重跑 db_init）
   mysql -h127.0.0.1 -uroot -p -e "DROP DATABASE IF EXISTS work_study; CREATE DATABASE work_study DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
   # 2) 启动一次后端，由 Flyway 重新建表（V1/V2）
   # 3) 重新导入种子（相对日期即刷新为导入当天）
   mysql -h127.0.0.1 -uwork_app -p work_study < docs/sql/seed.sql
   ```
   注意：重建空库会清空演示期间产生的全部业务数据，仅用于本地演示环境。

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
# 后端（本地开发示例；JWT_SECRET 须 ≥32 字节，下例为 40 字符演示值，请自行替换）
cd backend
SPRING_PROFILES_ACTIVE=dev DB_USERNAME=work_app DB_PASSWORD=你的密码 JWT_SECRET=dev-only-0123456789abcdef0123456789abcdef mvn spring-boot:run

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

- `docs/接口总表.md`：全部 107 个接口清单（随代码自动生成）
- `docs/部署与回滚手册.md`：生产部署、环境变量、数据库迁移与回滚步骤
- `docs/CHANGELOG.md`：版本变更记录
- `docs/01_可行性研究报告.md` ~ `docs/05_详细设计说明书.md`、`docs/业务流程文档.md`、`docs/测试用例文档.md` 等原始设计资料
- `docs/sql/schema.sql`：建表参考（与 Flyway V1 同步维护）
