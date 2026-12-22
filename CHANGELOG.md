# 变更记录（CHANGELOG）

> 遵循《07_发布与部署规范》§4.5：版本 / 日期 / 变更。

## [v1.4.2] - 2026-12-22

### 第五轮 issues 修复（#24 及 #4/#6/#9/#10/#11/#20 复验残留）
- 管理员学生管理（#24）：学生列表改 LinkedHashMap 并对 phone 等可空字段兜底空串，无手机号学生不再导致整页 500；状态筛选下推到查询（先取该状态 userId 集合再分页），total 与页内容一致；冻结学生时自增 tokenVersion 并删除 refresh 单槽，旧 access token 立即 401，与接口总表承诺一致。
- 移动端请求层（#6/#9）：`request.js` 支持 `options.params` 序列化拼 query，修复周/月批量确认与单位退出审批因参数丢失必 400 的问题。
- 工时历史日期（#6）：Web 单位工时确认页与移动双端工时页新增参考日期选择（默认今天），跨周/跨月历史待确认工时可查看并确认。
- 种子保证金账本（#4）：seed 保证金改为公式可复算金额（薪资×人数×S档5%），补 RECHARGE 初始充值流水，PAID 扣减方向与代码语义一致，下架退款账实相符；线上测试资料基线同步。
- README 演示路径（#11）：统一数据库账号为 `work_app`（db_init 补 127.0.0.1 同名账号）、占位符统一 `<STRONG_PASSWORD>`、JWT_SECRET 示例改为 ≥32 字节演示值；README.en 修正建库→启动迁移→导 seed 顺序并补启动环境变量。
- 文档口径（#10）：论文正文/摘要样例/概要设计/详细设计/接口规范/追溯矩阵中「数据权限拦截器 + @RequirePermission 二次校验」改为「Service 层归属校验 + @RequireRole 角色拦截器（权限点预留）」；智能推荐降级为预留设计并删除论文接口表 recommend 行，相关图表与生成脚本同步；论文表数口径修正为 27 实体 + 9 预留。
- 前端入口补全（#20）：Web 顶栏新增「个人资料」编辑弹窗、移动端个人中心点击卡片编辑资料（双端封装 `PUT /auth/profile`）；单位岗位页新增删除按钮（待审核/已驳回/已下架，退保证金）并修正编辑按钮状态与后端一致；Web/移动岗位列表新增工作地点与薪资区间筛选。

## [v1.4.1] - 2026-12-22

### 毕业设计标准收尾
- 分类重建：同名重建恢复逻辑删除原记录并更新排序，保持历史岗位外键有效；有效同名仍返回 409。
- 单位自助充值：新增专用 `SelfRechargeRequest` 与模拟支付提示，默认业务号改服务端 UUID，前端二次确认“演示环境不对接真实支付”。
- 考勤：抽取 `AttendanceTimeUtil` 统一迟到/早退判定并补单元测试；补录操作人统一记录 userId，ABSENT/LEAVE_APPROVED 不生成计薪工时。
- 信誉等级：抽取 `ReputationLevelUtil`（S≥95/A≥85/B≥70/C<70）并补边界单测；新注册单位 100 分对应 S 档，种子单位等级同步；分数变动后自动重算等级。
- 登录口径：明确单端登录，新登录自增 tokenVersion 使旧 access token 立即失效；接口总表同步说明。
- 低优先级清理：批量审核 DTO 限 100 条；工资确认条件增加 `status=PAID`；纠纷类型/描述长度校验；公告下架改发 OFFLINE 并展示已下架；种子删除无用 WEEK 行并补 9-03 PENDING 日工时。
- Web 包体积：Element Plus 图标改为 27 个按需注册，主包体积明显下降。
- 文档：接口总表补全 11 个缺失端点并对齐角色；详细设计补充 v1.4.1 业务口径；测试用例补充考勤/信誉/分类/登录/充值用例。

## [v1.4.0] - 2026-12-22

### 第四轮 issues 修复（#15–#23 及旧 issue 复验）
- 权限与统计隔离：仲裁申请方改为类型+ID 精确匹配；`stats/job-distribution` 仅 ADMIN/EMPLOYER 并按单位过滤，`salary-trend` 按单位过滤；概览补充冻结保证金与确认工时口径。
- 岗位生命周期：下架条件更新并取消在途报名、通知学生与收藏人、释放岗位名额；新增岗位删除接口；岗位详情对非发布态做可见性控制；岗位列表支持地点/薪资区间/多字段关键字搜索；批量审核去重限流并加事务。
- 通知闭环：新增管理员待办通知（申诉/审核/仲裁等）、申诉结果通知双方、公告发布通知目标角色并正确维护发布时间；Web 与移动端新增未读角标、消息中心按类型跳转与消息文案对齐。
- 业务补全：新增黑名单与学生账号管理接口及后台页面、个人资料修改接口；保证金调整统一关联业务号幂等并支持单位自助充值；纠纷 REFUND 生成退款流水；单位考勤补录与迟到/早退自动判定；退出流程落 `work_employment_exit`；工资导出 CSV 与已发金额展示、周期重叠筛选。
- 健壮性：分页上限统一 100；全局异常将参数/唯一键异常映射为 400/409；登录失败 Redis 限速锁定；乐观锁插件启用；敏感 SQL 日志关闭；修复分类重建冲突、纠纷空集合查询、工资导出字段等。
## [v1.3.0] - 2026-12-21

### 安全与脱敏（#1 / #11）
- **历史密钥/演示口令已轮换声明**：仓库历史中曾出现的数据库口令、JWT 密钥与演示账号旧口令均已全部更换并改为环境变量注入（`DB_PASSWORD`/`REDIS_PASSWORD`/`JWT_SECRET`），本次发布的 seed 仅保留轮换后口令对应的真实 BCrypt 密文；`scripts/smoke_m1.ps1` 移除默认密码 fallback，仅从 `$env:SMOKE_PASSWORD` 读取；回归报告与截图脚本不再包含明文口令；线上 IP 已从全仓文档移除。
- `.gitignore` 新增 `.env.*`（保留 `*.example`）与 `*.jar`。

### 后端（#2 #3 #4 #5 #9 #12 #14）
- 纠纷/信誉/评价/仲裁/保证金流水/岗位收藏等列表接口补齐类型限定与归属校验；`stats/salary-trend` 限定 ADMIN/EMPLOYER 并按发放时间统计；概览新增低信誉人数口径。
- 工资申诉：驳回恢复 `prevStatus`（APPROVED/PAID），同一结算单仅可申诉一次；申诉成立回 `PENDING_SUBMIT` 保留已发 `paidAmount` 差额补发；发放确认仅允许 PAID 且凭证必填。
- 保证金：DEDUCT 前校验已冻结且不超过冻结额；岗位审核驳回退还保证金；下架只条件清零 `depositAmount` 不写回旧状态；纠纷重复提交拦截；保证金入账唯一键幂等并发送通知。
- 雇佣/考勤/请假/工时：退出或终止回写报名 `CANCELLED`；考勤单日 24h 上限、请假期间禁签到、未签退禁重复签到；请假批准联动清零当日工时；新增 `POST /api/v1/workhours/confirm-period` 按周期批量确认，期望工时上限 24。
- 单位档案：新增 `GET /api/v1/employers/profile` 与 `POST /api/v1/employers/profile/resubmit`（被拒单位修改重提）；注册必填 unitType/contactPhone。
- 移除未使用的 H2 测试依赖；CI 增加 `mvn -B -ntp package -DskipTests`。

### 前端（Web / 移动端 #6 #9 #13 #14）
- Web 新增报名申诉入口、管理员报名申诉审核页、管理员工时申诉页、单位档案页（含驳回重提）、雇佣管理页；工时确认默认 DAY、非 DAY 走周期批量确认；工资修改重提/凭证校验/驳回说明必填；单位岗位页错误态与重试；收藏防重；全局错误 toast 1.5s 去重；币种/字典常量补充 `hasDeduction` 断言并删除 `UNIT_APPROVED`。
- 移动端：报名/单位报名审核页签对齐状态机（`AWAIT_STUDENT_CONFIRM`，拒绝原因必填）；工时查询仅 CONFIRMED+DAY 行可申诉、期望工时 0~24；单位工时周期确认；消息未读数解析修复；单位档案字段对齐与驳回重提；雇佣列表支持学生退出/单位审核/终止；4 个共享页补角色守卫；登录 redirect 跳转与 `.demo-tip` 样式问题修复；字典测试改为反向断言。

### 数据库与部署（#11）
- Flyway：V1 全部改为 `CREATE TABLE IF NOT EXISTS` 且无 `DROP`；新增 `V2__upgrade_existing_schema.sql` 通过 information_schema 条件补列/补索引，旧库无损升级；`baseline-version: 1`。
- `docs/sql/schema.sql` 与 V1 同步（active_key/shift_count/paid_amount/prev_status/available_balance/frozen_balance/uk_deposit_biz/frozen_amount）；`docs/sql/seed.sql` 修正 BCrypt、DAY 工时与保证金流水一致。
- `deploy/verify-prod.sh` 仅对 HTTPS 目标执行 HSTS 断言；README/README.en 更新演示路径与真实技术栈。

### 文档与契约（#10）
- 修正论文、概要设计、详细设计、技术选型与开发计划中失实的 Spring Security 过滤器链、DataPermissionInterceptor、EasyExcel、Hutool、jjwt 0.11 等描述，统一为真实技术栈（自研 AuthInterceptor + RBAC 注解 + Service 归属校验）。
- 根目录 `接口总表.md` 改为指向 `docs/接口总表.md`；接口总表补充 confirm-period、employers/profile/resubmit、health 及匿名/角色口径。
- `docs/design/10_表实体映射.md` 更新为 26 个在用实体 + 10 张无实体预留/权限初始化表；`docs/design/08_字典与状态机总表.md` 删除 `UNIT_APPROVED`、补齐工资申诉恢复/差额补发、纠纷与退出联动；数据库表清单与论文统一为 36 张表（26 在用 + 2 权限初始化 + 8 预留）；发布规范补充 Flyway 升级、口令策略与密钥轮换说明。

### 测试与已知边界
- 新增/更新单元测试：`DepositServiceImplTest`（3）、`SalaryServiceImplTest`（5）、JWT 测试（4），后端 `mvn -o test` 12 用例通过；Web `constants.test.mjs` 4 用例通过并构建成功；移动端 `dict.test.mjs` 3 用例通过并构建成功。
- 已知限制：同一雇佣同一周期并发创建工资结算单尚无数据库唯一键约束，当前依赖应用层重叠校验（同一周期已有结算单则拒绝），并发极端场景按接受现状在文档中注明。

## [v1.2.0] - 2026-09-10

### 新增
- **uni-app 移动端（H5）**：`mobile/` 工程，Vue3 + Vite，覆盖学生端完整功能 + 单位端核心功能：
  - 自定义 tabBar（5 tab）、香芋·奶甜主题 scss 变量复刻、气泡组件体系
  - 学生端：登录/首页（岗位推荐+公告+快捷入口）/岗位列表/岗位详情/我的报名/雇佣记录/考勤打卡/请假/我的工时/我的工资/信誉评价/劳动纠纷/消息中心/我的
  - 单位端：工作台/报名审核/工时确认/工资结算/我的
  - 401 静默刷新（refresh token 重放 + 并发队列）
- **通知与消息模块**：后端 `modules/notice`（公告/站内消息，4 触发点：报名审核、工资发放、纠纷处理、雇佣退出审核）；web 端公告管理/通知公告/消息中心 3 页；移动端首页公告区 + 消息中心
- **ECharts 统计图表**：`web` 按需引入 echarts 封装 `EChart.vue`；管理端/单位端统计看板接入岗位分类分布（环形图）+ 近 8 周工资发放趋势（柱状图）；后端新增 `/stats/job-distribution`、`/stats/salary-trend` 两接口

### 修复
- 移动端 `pages/dispute/list.vue` 函数重名（submitStatement）编译错误
- 移动端 M1：岗位详情"岗位要求/工作地点"乱码（第 7 号岗位脏数据修正为正常中文）
- 移动端 M2：工资页扣除明细显示"?"（hasDeduction/deductionText 迁移至 `utils/dict.js` 显式导入，规避 tree-shaking 移除；并修正 `deduction_detail='?'` 脏数据）
- 移动端 M4（P0）：角色隔离失效——学生可越权访问全部 5 个单位端页面。新增 `utils/guard.js` 页级守卫（ROLE_PATHS 角色路径映射），15 个角色专属页 `onShow` 接入；`auth.js` 存储双通道（uni API + localStorage 兜底，兼容 uni-h5 `{type,data}` 包装格式），`guard.js` 导航/提示降级兜底；修复 `jobs/list.vue` 缺失 `onShow` 导入

## [v1.1.0] - 2026-09-09

### 新增
- 全站 UI 重塑为「香芋·奶甜」设计系统（theme.css）：
  - 主色香芋紫（#AE96DC）、语义色藤绿/奶油黄/玫红/灰紫，完整覆盖 Element Plus 变量
  - 自定义 token（圆角 12/18、柔紫阴影、间距体系）与工具类（波点纹理/气泡圆角/卡片悬停）
- 登录页重设计：波点渐变背景 + 弥散光斑 + 花瓣 Logo + 白色圆角卡片
- 主布局重设计：奶白侧边栏、气泡 Logo、胶囊选中菜单、毛玻璃顶栏
- 工作台重设计：波点渐变欢迎横幅、气泡统计卡、快捷入口胶囊
- 统计看板（管理端/单位端）渐变指标卡
- 尊重 prefers-reduced-motion 减弱动效

### 修复
- 清理全站旧主题色（#409EFF 等 Element Plus 默认蓝色）残留

## [v1.0.0] - 2026-09-09

### 新增
- 首个稳定版：岗位闭环、考勤工时、工资结算、信誉仲裁、纠纷处理五大业务模块
- 管理端统计看板、单位审核、工作台（欢迎横幅/统计卡/快捷入口/待办）
- 修改密码页面

### 修复
- 线上测试 8 项缺陷全部修复并回归验证（角色隔离、接口查询、工资发放等）
- 学生越权查看待审核岗位的数据泄露漏洞
