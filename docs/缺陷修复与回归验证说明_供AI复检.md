# 缺陷修复与回归验证说明（供 AI 复检）

> **文档定位**：本文件是给后续 AI（或人工）对生产环境 `http://101.35.239.218` 进行复检的交接说明。
> 包含：已修复缺陷的根因与修复方案、部署现状、已验证证据、以及**待复检清单与测试方法**。
> 上一份测试材料见《线上测试资料_供AI测试.md》。

---

## 1. 环境信息

| 项目 | 值 |
|------|-----|
| 线上地址 | http://101.35.239.218 |
| 后端 | Spring Boot 3.3.5，端口 8080，systemd 服务 `workstudy.service`，JAR 位于 `/opt/workstudy/backend/work-study-server-0.1.0-SNAPSHOT.jar` |
| 前端 | Vite 构建产物部署于 `/opt/workstudy/web`（nginx 托管） |
| 数据库 | MySQL `work_study`（用户 `work_app`） |
| API 前缀 | `/api/v1`，Bearer Token 鉴权，成功码 `code=0` |
| 演示账号 | admin / stu01 / stu02 / stu03 / lib01 / lab01 / corp01 / office01，密码统一 `<测试密码>` |
| 代码仓库 | Gitee `lbytuuue/part-time-jobs-on-campus`，修复提交 `d487d0a` |

---

## 2. 部署现状（时间线）

| 时间(CST) | 事件 |
|-----------|------|
| 18:11 | 修复版后端 JAR 上传至服务器 |
| 18:14 | 后端服务重启，加载修复版 JAR |
| 18:15 | 修复版前端 dist 上传并替换（清空旧 assets，64 个新资源） |
| 18:20 | 追加修复"岗位状态可见性漏洞"后，后端二次重启（当前运行版本） |
| ~18:30 | 保证金存量脏数据修正（SQL） |
| ~18:35 | 修复代码提交并推送 Gitee（`d487d0a`） |
| 18:59 | 第二轮修复（工资发放凭证号类型）部署：后端重启、前端更新；提交 `d5d4290` |
| 19:21 | 第三轮：修改密码页面部署（前端更新，66 个资源） |
| 19:27 | 第三轮：仲裁回滚维度计算修复，后端重启；提交 `39fc995` |

> 复检前请确认：后端进程启动时间应晚于 19:27，前端 index.html 时间为 19:21。

---

## 3. 缺陷修复明细

### 缺陷1：角色隔离完全失效（越权访问）— P0 严重

**根因**：
- 前端路由守卫缺失，任意角色可直接输入 URL 进入管理端/单位端页面；
- 后端部分管理接口缺少 `@RequireRole`（如 `EmployerAdminController`），接口层未做角色校验；
- 岗位搜索 `GET /jobs` 存在状态参数绕过：非管理员显式传 `status=PENDING_REVIEW` 可窥探待审核岗位（本次复检额外发现并修复）。

**修复方案**（纵深防御）：
1. 后端：
   - `EmployerAdminController` 类级补 `@RequireRole({"ADMIN"})`；
   - `JobServiceImpl.search()` 重写状态过滤：仅 `admin` 或本单位雇主（`isEmployerSelf`）可传 status 过滤，其余用户强制 `status=PUBLISHED`（文件 `modules/job/service/impl/JobServiceImpl.java` 第 75-81 行）；
   - 原有其他管理接口（岗位审核 `POST /jobs/{id}/audit`、批量审核、收藏等）已带 `@RequireRole`。
2. 前端：`web/src/router/index.js` 增加角色路径映射 `ROLE_PATHS` + `router.beforeEach` 守卫，无权访问时提示"当前账号无权访问该页面"并跳转工作台。

**验证证据（18:21-18:24 生产实测）**：
- 学生 stu01 token 调 `POST /api/v1/jobs/1/audit` → **HTTP 403** "角色无权访问"；
- 学生调 `POST /api/v1/admin/employers/1/audit` → **403**；
- 学生调 `POST /api/v1/jobs/batch-audit` → **403**；
- 学生 `GET /jobs?status=PENDING_REVIEW` → 仅返回 5 条 PUBLISHED，无待审核岗位（修复前可见 jobId=6）；
- lib01 `GET /jobs?status=PENDING_REVIEW&employerId=99`（别家单位）→ 0 条；
- 前端主包 `index-C9x0Df-Z.js` 已包含守卫文案"当前账号无权访问该页面"。

---

### 缺陷2：报名查询接口持续 500 — P0 严重

**根因**：`ApplicationController`/`ApplicationService.page()` 中 `jobId` 参数声明为 `String`，前端传 null 时触发 `NumberFormatException: Cannot parse null string`；同时过滤条件缺少 `jobId != null` 判空。

**修复方案**：
- `ApplicationController`、`ApplicationService`、`ApplicationServiceImpl.page()` 将 `jobId` 由 `String` 改为 `Long`；
- 查询条件改为 `.eq(jobId != null, Application::getJobId, jobId)`；
- 该接口同时是学生登录后初始化数据源之一，**缺陷4 的"登录即报系统异常"由此根因连带修复**。

**验证证据**：stu01 `GET /api/v1/applications?page=1&size=10` → **HTTP 200，code=0，total=1**（修复前 500）。

---

### 缺陷3：请假提交接口 500 — P1

**根因**：前端提交 `LocalDateTime` 字符串 `yyyy-MM-dd HH:mm:ss`，后端默认 Jackson 反序列化期望 `ISO-8601`（`T` 分隔），导致 `DateTimeParseException`。

**修复方案**：新增全局配置 `config/JacksonConfig.java`，统一 `LocalDateTime` 序列化/反序列化格式为 `yyyy-MM-dd HH:mm:ss`。

**验证证据**：stu01 `POST /api/v1/leaves`（合法载荷：`employmentId=1, leaveType=SICK, reason, startTime="2026-09-10 09:00:00", endTime="2026-09-10 12:00:00"`）→ **code=0，新请假单 ID=2**。

> 注意：接口参数名为 `employmentId` 与 `leaveType`（非 `jobId`/`type`），复检时勿用错字段，否则返回 400 属正常校验。

---

### 缺陷4：学生登录出现"系统异常"提示 — P2

**根因**：即缺陷 2 的报名列表 500 在登录后初始化（工作台/待办）时被全局异常处理捕获，前端弹出统一错误提示。

**修复方案**：随缺陷 2 一并修复（无独立改动）。

**验证证据**：stu01 登录成功且无初始化报错；报名列表接口返回正常。

---

### 缺陷5：工资"发放"按钮点击无反应 — P1

**根因**：`AdminSalaryView.vue` 模板 `@click="doPay(row)"` 绑定了不存在的方法，实际方法名为 `openPay`。

**修复方案**：模板事件改为 `@click="openPay(row)"`（`web/src/views/salary/AdminSalaryView.vue`）。

**验证证据**：前端已重新构建并部署；待浏览器端复检：管理员对"已审核待发放"工资单点击"发放"应弹出确认对话框，确认后状态流转。

---

### 缺陷6：单位端岗位管理数据隔离问题 — P3

**根因**：`EmployerJobsView` 岗位列表未传 `employerId` 过滤参数，且后端对非本人单位也放行 status 过滤（见缺陷 1 修复）。

**修复方案**：
- 前端：登录后从 `GET /auth/profile` 取 `profile.id` 作为 `employerId` 传入 `searchJobs`（`EmployerJobsView.vue` + `api/auth.js` 补充资料字段）；
- 后端：配合缺陷 1 的搜索逻辑收紧。

**验证证据**：lib01（employer_id=1）传 `employerId=1` 查询返回本单位 5 个岗位；跨单位查待审核返回 0 条。

---

### 缺陷7：发布岗位后保证金余额异常增加 — P3

**根因**：`DepositServiceImpl.payForJob()` 中 `newBalance = previousBalance.add(amount)`，应为扣减。

**修复方案**：改为 `previousBalance.subtract(amount)`；余额不足时抛出"可用保证金余额不足"。

**存量脏数据修正**：lib01 的历史错误流水（id=6，PAID 1.50 → balance 351.50，应为 348.50）已通过 SQL 直接修正：
```sql
UPDATE work_deposit_record SET balance=348.50 WHERE id=6 AND employer_id=1;
```

**验证证据**：lib01 `GET /api/v1/deposits/balance` → **348.50**（修复前 351.50）。

---

### 缺陷8：工资结算可能重复计算工时 — P3

**根因**：`SalaryServiceImpl.confirmedHours()` 汇总确认工时未排除已结算周期，重复生成结算单会重复计酬。

**修复方案**：新增 `covered(WorkWorkhour, WorkSalarySettlement)` 周期包含判断（工时周期落在某张非"提交中"结算单周期内则排除），汇总时过滤。

**验证证据**：代码级修复，已打包部署；建议复检时按下面"待复检清单 8"做端到端验证。

---

## 3.5 第二轮复检问题处理（2026-09-09 晚）

### 新问题1：工资发放后端接口 500 — 已修复并验证

**现象**：复检 AI 在"发放"弹窗填写凭证号 `PAY20260909001` 提交后，`POST /api/v1/salaries/{id}/pay` 返回 500。

**根因**（nginx 日志 18:35:18 + app.log 第 962 行堆栈确认）：
- 前端"凭证编号"输入框语义为业务字符串（用户可填 `PAY20260909001` 这类流水号），但后端 `SalaryPayRequest.voucherId` 声明为 `Long`；
- Jackson 反序列化字符串→Long 失败抛 `HttpMessageNotReadableException`，而全局异常处理器未映射该异常，落入兜底 `Exception` → 500。

**修复方案**：
1. 后端：`SalaryPayRequest`、`WorkSalarySettlement` 实体、`SalarySettlementVO` 三处 `voucherId` 类型 `Long → String`；
2. 数据库：`ALTER TABLE work_salary_settlement MODIFY voucher_id varchar(64)`；
3. 防御性：`GlobalExceptionHandler` 新增 `HttpMessageNotReadableException → HTTP 400`，避免同类"请求体类型错误"再返回 500；
4. 前端：`payForm.voucherId` 初始值 `null → ''`。

**验证证据（生产实测，工资全流程闭环）**：
- 创建结算单 id=3（周期 09-10~09-16）→ 提交 → admin 审核 → **发放（凭证号 `PAY20260909001`）成功 code=0** → stu01 确认成功；
- 结算单 id=3 终态：`status=PAID, confirmStatus=CONFIRMED, voucher_id=PAY20260909001`（varchar 存储正确）。

**附带验证**：对已存在周期（09-01~09-09）重复创建结算单返回 `20001 数据冲突`（业务拦截，非 500），与缺陷 8 工时去重逻辑配合正常。

### 新问题2：病假记录乱码 — 非系统缺陷，脏数据已修正

**排查结论**：
- 乱码记录为 `work_leave_request` id=2（`reason = "????-????"`，HEX 全为 `0x3F`），为**第一轮回归时用 PowerShell API 发送中文被 GBK 编码替换所致**（测试工具问题）；
- 系统中文链路本身正常：复检 AI 经前端提交的 id=1、id=3 记录中文完好（合法 UTF-8）；
- 本次用 UTF-8 文件体经 API 提交中文（id=4："发烧感冒需要休息，中文链路验证"）存储正常，HEX 为合法 UTF-8。

**处理**：已 SQL 修正 id=2 的 reason 为"回归验证-身体不适"。

> 给复检 AI 的提示：**不要用 PowerShell 的 `Invoke-RestMethod` 直接传中文 JSON**（默认 GBK 编码会损坏中文）；应使用 `curl --data-binary @file`（UTF-8 文件）或浏览器前端操作。

---

## 3.6 第三轮补充（2026-09-09 晚，提交 39fc995）

### 新功能：修改密码（原"开发中"占位 → 已实现）

- 后端 `PUT /api/v1/auth/password` 接口早已存在（`ChangePasswordRequest{oldPassword,newPassword}`），仅缺前端；
- 新增 `web/src/views/auth/ChangePasswordView.vue`（原密码/新密码/确认校验，成功后登出重新登录）；
- 路由 `/password` + 顶栏下拉"修改密码"跳转；
- **实测通过**：<测试密码>→abcd1234 成功 → 新密码可登录 → 旧密码登录失败(10003) → 错误原密码修改被拦截(10000"原密码不正确") → 已还原 <测试密码>。

### 新缺陷修复：仲裁通过后信誉分回滚值为 0（真实 bug）

**现象**：仲裁通过后流水显示 `ARBITRATION_PASS 0.00 → 100.00`，本应回滚 -2 至 98。

**根因**：创建评价时单位评学生按 **3 维度**平均（attitude/attendance/quality），而仲裁回滚与"标记无效"逻辑按 **4 维度补位**平均（第 4 维补 0），维度分组不一致导致 delta 计算错误（如 4,4,4 → 创建时 +2，回滚时 (4+4+4+0)/4=3 → 0）。

**修复**：新增 `reputationDeltaOf(evaluation)` 按评价方类型统一维度分组（学生评单位 4 维、单位评学生 3 维），`invalidateEvaluation` 与 `auditArbitration` 共用。

**实测验证**：lib01 对评价 id=1（均分 4.5→+2）发起仲裁 → admin 通过 → 信誉分 100→98，流水 `ARBITRATION_PASS -2.00 → 98.00` ✓

### 补测模块结果（全部通过）

| 模块 | 结果 |
|------|------|
| 信誉双向评价 | 幂等拦截正确（同一方同一雇佣仅一次） |
| 信誉分联动 | +2 生效且上限 100 clamp 正确 |
| 信誉仲裁 | 创建→审核→评价失效 INVALID→回滚（修复后） |
| 劳动纠纷 | 创建→说明→受理(冻结保证金)→结案 RESOLVED |
| 统计看板 | admin overview 与单位 employer 口径一致（salaryPaid=3/140元、depositBalance=348.50） |

### 端到端全链路验证（20 步全部通过）

发岗（保证金 348.50→346.50 扣减 ✓）→ 审核 → 报名 → 录用 → 确认录用(ACTIVE, 雇佣id=2) → 签到 → 签退(生成工时) → 工时确认 → 生成结算单 → 提交 → 审核 → 发放(凭证号 PAY-E2E-001) → 学生确认(PAID+CONFIRMED) → 双向互评 → 信誉分联动（lib01 98→100、stu02 clamp 100）。

---

## 4. 待复检清单（另一 AI 的检查任务）

> 以下项目在当前修复轮次中**未做浏览器端深度验证**（受时间/权限限制），建议逐项执行。

### 4.1 回归项（修复直接影响面）

| # | 场景 | 操作 | 预期 |
|---|------|------|------|
| 1 | 前端路由守卫 | 学生登录后地址栏输入 `/admin-jobs`、`/admin-employers` | 提示"当前账号无权访问该页面"，跳转工作台，页面不加载管理数据 |
| 2 | 前端路由守卫 | 单位 lib01 登录后输入 `/admin-jobs` | 同上；stu01 输入 `/employer-jobs` 同理被拦 |
| 3 | 报名→审核→录用链路 | stu01 报名已发布岗位 → lib01 在"报名审核"查看并录用 | 列表正常加载（不再 500）；录用后状态流转至 AWAIT_STUDENT_CONFIRM |
| 4 | 学生确认录用 | stu01 在"我的报名"确认录用 | 24 小时内确认成功，生成雇佣记录 |
| 5 | 请假申请 | stu01 提交合法请假单 | 成功；lib01 在"请假审核"可见并可通过/驳回 |
| 6 | 工资发放闭环 | admin 对"已审核待发放"工资单点"发放" | 弹出确认框，确认后状态 → 待学生确认；stu01 可确认到账 |
| 7 | 单位岗位隔离 | lib01 查看岗位管理列表 | 仅显示本单位岗位（5 个），不含物理实验室/华晨科技 |
| 8 | 工资结算工时去重 | lib01 对已结算周期再次生成结算单 | 工时排除已结算周期部分，避免重复计酬 |
| 9 | 保证金扣减 | lib01 发布新岗位（余额 348.50） | 余额按 `岗位工资×招募人数×比例%` 扣减，流水 balance 递减 |
| 10 | 数据窥探 | 学生/单位对 `GET /jobs` 传 `status=PENDING_REVIEW` | 仅返回 PUBLISHED 岗位 |

### 4.2 未测模块（原报告遗留，建议补测）

- 单位端考勤管理（补打卡/异常处理）
- 学生端工资确认（依赖 4.1-6 打通）
- 信誉评价（双向评价、信誉分联动、仲裁恢复）
- 劳动纠纷（创建→单位说明→管理员介入→冻结/扣减保证金→结案）
- 管理端信誉仲裁、纠纷处理、统计看板（三端统计一致性）
- 修改密码（侧边栏"修改密码"仍标记"开发中"，复检时请忽略或提示未实现）
- 端到端业务场景：发岗→审核→报名→录用→考勤→工时→结算→发放→确认→互评

### 4.3 复检方法速查

```
# 登录拿 token
curl -s -X POST http://101.35.239.218/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"stu01","password":"<测试密码>"}'
# 返回 data.accessToken；后续请求头 Authorization: Bearer <token>

# 常用接口
GET  /api/v1/jobs?status=PUBLISHED        # 岗位列表
GET  /api/v1/applications?page=1&size=10  # 我的报名（学生）/ 本单位报名（单位）
POST /api/v1/leaves                       # 提交请假 {employmentId,leaveType,reason,startTime,endTime}
GET  /api/v1/deposits/balance             # 单位保证金余额
GET  /api/v1/auth/profile                 # 当前用户资料（含单位 profile.id）
```

---

## 5. 给复检 AI 的注意事项

1. **勿用错字段**：请假参数为 `employmentId`/`leaveType`；岗位发布后为 `PENDING_REVIEW` 需管理员审核并冻结（扣减）保证金。
2. **浏览器端测试用演示账号**，避免创建过多重复测试数据影响统计看板基线（岗位8/雇佣1/工资1等为初始基线，可先记录再比对）。
3. **越权测试是安全项**：务必用学生 token 尝试管理端写接口，预期 403；若出现 200 立即上报。
4. 复检发现问题时，优先查后端日志：`ssh community-server "sudo journalctl -u workstudy.service -n 100 --no-pager"`。
5. 修复提交为 `d487d0a`，若需回滚可 `git revert`。

---

*文档生成时间：2026-09-09；生成依据：线上测试报告 + 生产实测证据。*

