# Campus Work-Study Management System

A full-stack management platform for university work-study programs, covering job publishing, applications, attendance & work-hour confirmation, salary settlement, deposits, reputation & arbitration, and disputes.

- **Backend**: Spring Boot 3.3.5, Java 17, MyBatis-Plus 3.5.7, MySQL 8.0, Redis 7, Flyway, JJWT 0.12.6, Knife4j 4.4.0 — custom `AuthInterceptor` + `@RequireRole` role checks + service-layer ownership checks (`@RequirePermission` reserved, not enforced yet), BCrypt password hashing
- **Web**: Vue 3 + Vite + Element Plus + ECharts (student / employer / admin portals)
- **Mobile H5**: uni-app (Vue 3 + Vite) for students and employers

## Repository Layout

| Path | Description |
|---|---|
| `backend/` | Spring Boot REST API (`/api/v1`) |
| `web/` | PC web frontend |
| `mobile/` | uni-app H5 frontend |
| `docs/` | Design, standards, API reference, SQL scripts and thesis materials |
| `scripts/` | Smoke test script (`smoke_m1.ps1`) |
| `deploy/` | Deployment verification script (`verify-prod.sh`) |

## Local Development

### 1. Database

```bash
# 1) Create database and the least-privilege account (replace <STRONG_PASSWORD> in the script first)
mysql -u root -p < deploy/db_init.sql

# 2) Start the backend once (see "Run" below) so Flyway creates the schema, then stop it

# 3) Optional demo data (local only), after V1/V2 migrations have run
mysql -h127.0.0.1 -uwork_app -p work_study < docs/sql/seed.sql
```

Schema is managed by Flyway on backend startup (do NOT import the seed into an empty database before tables exist):
- Fresh database: runs `V1__init_schema.sql` (all `CREATE TABLE IF NOT EXISTS`, no `DROP`) then `V2__upgrade_existing_schema.sql`.
- Existing database: `baseline-on-migrate: true` with `baseline-version: 1`, so V1 is skipped and only V2 (idempotent conditional column/index additions) runs without deleting data.

Re-importing the seed: `seed.sql` uses fixed primary keys and plain INSERTs, so importing it twice into the same database fails with duplicate-key errors (existing data is not corrupted). To refresh the relative demo dates, recreate an empty database first (stop the backend; as root: `DROP DATABASE work_study; CREATE DATABASE work_study DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;` — the `work_app` account and its database-level grants survive), start the backend once so Flyway rebuilds the tables, then import the seed again. See README.md "重置演示数据" for the full steps. This wipes all demo business data; local demo only.

### 2. Environment Variables

Inject via environment variables (see `backend/src/main/resources/application.yml`): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PASSWORD`, `JWT_SECRET`. Never commit `.env` files or real secrets.

### 3. Run

```bash
# Backend (local dev; JWT_SECRET must be >= 32 bytes, the 40-char value below is a demo placeholder)
cd backend
SPRING_PROFILES_ACTIVE=dev DB_USERNAME=work_app DB_PASSWORD=your-password JWT_SECRET=dev-only-0123456789abcdef0123456789abcdef mvn spring-boot:run

# Web
cd web && npm install && npm run dev

# Mobile H5
cd mobile && npm install && npm run dev:h5
```

Demo accounts (student `stu01`, employer `corp01`, admin `admin`) share the rotated demo password described in `docs/sql/seed.sql` / `README.md`; seed stores only a real BCrypt hash. Change it for any non-demo deployment.

## Quality Gates

- Backend: `cd backend && mvn -o test` (deposit idempotency, salary appeal state restoration & re-settlement, JWT)
- Web: `cd web && node --test tests/constants.test.mjs && npm run build`
- Mobile: `cd mobile && node --test tests/dict.test.mjs && npm run build:h5`
- Smoke: set `SMOKE_PASSWORD` then run `scripts/smoke_m1.ps1` (no hard-coded password fallback)
- Deployment verification: `deploy/verify-prod.sh` (HSTS assertion only for HTTPS targets)

## Documentation

Start from `docs/接口总表.md`, `docs/05_详细设计说明书.md`, `docs/数据库表清单.md` and `docs/design/10_表实体映射.md`. Meeting notes and change history are in `CHANGELOG.md`. The repository does not contain production credentials, server IPs, or obsolete technology claims (Spring Security filter chain, DataPermission, EasyExcel, Hutool).
