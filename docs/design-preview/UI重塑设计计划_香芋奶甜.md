# 高校勤工助学管理系统 — UI 重塑设计计划（香芋·奶甜）

> **版本**：v1.1 迭代 · 变更分支：dev
> **方法论**：uicraft（web-app-development 插件）+ frontend-design
> **目标**：全站从 Element Plus 默认蓝"换皮"为有明确设计观点的「香芋·奶甜」体系，同时不牺牲可用性、可及性、性能

---

## 1. 设计上下文（Design Context）

### 1.1 产品与用户

| 维度 | 内容 |
|---|---|
| 产品 | 高校勤工助学管理系统（B/S，Vue3 + Element Plus + Spring Boot） |
| 用户 | 学生（找岗/打工/查工资）、雇佣单位（发岗/核工时/结算）、学校管理员（监管/审核） |
| 核心任务 | 岗位报名、考勤工时、工资结算、信誉仲裁、劳动纠纷、统计 |
| 使用情境 | 校内日常使用，学生用手机/电脑，单位与管理员多在大屏 |

### 1.2 品牌人格与情绪目标

- **人格三词**：温暖、年轻、可信
- **情绪目标**：让"勤工助学"这件事感觉亲切而非行政冰冷——学生愿意打开、单位觉得正规、管理员看着清爽
- **反参照（不要做成）**：老式行政系统的深蓝灰、通用 SaaS 的蓝色调、AI 默认紫渐变、重投影玻璃拟态

### 1.3 设计原则（后续所有决策的依据）

1. **温暖优先**：冷灰色一律换暖调（奶白底、暖边框），主色用香芋紫而非冷蓝
2. **一处亮点**：每页一个记忆点（波点横幅、气泡图标、奶油黄点缀），其余保持克制
3. **语义色不动摇**：金额/保证金=奶油黄、成功=藤绿、错误=玫红，全站唯一含义
4. **圆润友好**：大圆角（控件 12px / 卡片 18px）+ 柔和阴影贯穿，贴合奶甜气质
5. **可及性不牺牲**：正文对比度 ≥ 4.5:1、UI 组件 ≥ 3:1、键盘焦点可见、尊重 reduced motion

---

## 2. 设计 Token（映射 Element Plus）

### 2.1 色板

| 角色 | 色值 | Element Plus 映射 | 用途 |
|---|---|---|---|
| 主色 香芋紫 | `#AE96DC` | `--el-color-primary` | 按钮、链接、选中、横幅 |
| 主色 hover | `#9E84D0` | `--el-color-primary-dark-2` | 主按钮 hover/active |
| 主色 深 | `#7B63B8` | （自定义 `--primary-deep`） | 文字强调、图标、边框 |
| 主色 浅底 | `#F0EBFA` / `#F7F4FC` | `light-5` / `light-9` | 选中底、标签底、悬停底 |
| 奶油黄 | `#E7C783` | （自定义 `--cream`） | 金额/保证金/警示语义、点缀 |
| 成功绿 | `#6FA383` | `--el-color-success` | 成功、已确认状态 |
| 错误玫红 | `#E2706A` | `--el-color-danger` | 错误、拒绝状态 |
| 页面底 | `#FDFBF9`（奶白） | `--el-bg-color-page` | 全局背景 |
| 侧边栏底 | `#FBF7F3`（奶白暖） | （自定义 `--side-bg`） | 侧边栏 |
| 卡片底 | `#FFFFFF` | `--el-bg-color` | 卡片、表格 |
| 边框 | `#F0E9F2`（暖紫灰） | `--el-border-color` | 边框、分隔线 |
| 主文字 | `#4A4357` | `--el-text-color-primary` | 正文 |
| 次文字 | `#8B839B` | `--el-text-color-regular` | 次级信息 |
| 弱文字 | `#B3A9C2` | `--el-text-color-secondary` | 占位、提示 |

> 主色派生（light-3/5/7/8/9）按 Element Plus 惯例用主色与白混合生成，保证同源一致。

### 2.2 形状 / 字体 / 阴影 / 间距

| Token | 值 | 说明 |
|---|---|---|
| 控件圆角 | `12px` | `--el-border-radius-base` |
| 卡片圆角 | `18px` | `--el-border-radius-round` 场景化、卡片专用类 |
| 气泡角 | `30% 70% 55% 45% / 45% 45% 55% 55%` | 图标底、logo、横幅装饰的签名形状 |
| 字体 | 系统栈：`-apple-system, "PingFang SC", "Microsoft YaHei", "Segoe UI", sans-serif` | 零加载成本；品牌字宽字距（letter-spacing 2-4px） |
| 数字 | `font-variant-numeric: tabular-nums` | 金额、工时、统计数据等宽对齐 |
| 阴影 | `0 4px 16px rgba(90,70,140,.07)` 起，hover 加深 | 分层 sm/md/lg，克制使用 |
| 间距 | 4pt 体系：4/8/12/16/24/32/48/64 | `--space-xs..xl`，命名按角色 |

### 2.3 签名元素（记忆点）

1. **波点纹理横幅**——工作台欢迎区：香芋渐变 + 右侧波点晕染（radial-gradient 圆点 + mask 渐变）
2. **气泡图标底**——统计卡片图标、logo、装饰，用不规则圆角形状，呼应"香芋圆润"
3. **奶油黄语义点**——选中菜单左侧圆点、金额数字、警示标签，全站唯一的"甜点色"
4. **圆润 logo**——香芋渐变气泡 + 奶油黄小圆点

---

## 3. 布局与排版

- **侧边栏**：224px 奶白暖底；菜单选中 = 浅紫底 + 深紫字 + 奶油黄圆点；logo 区气泡图形 + 宽字距品牌字
- **顶栏**：半透明奶白 + 模糊（backdrop-filter）；面包屑 + 用户信息（气泡头像）
- **内容区**：max-width 1240px，留白 26-28px
- **排版层级**：页面标题 20-24px/600、卡片标题 15-16px/600、正文 14px、次级 13px、弱 12px；层级用"尺寸+字重+间距"叠加，不只靠大小
- **卡片克制**：只有真正独立的可操作内容才用卡（统计、快捷入口、表格容器），禁止卡片套卡片
- **响应式**：1080px 侧边栏收窄至 200px、720px 隐藏侧边栏；统计卡 4→2→2 列；面板两栏→单栏

---

## 4. 页面分组与实施清单

| 组 | 页面 | 重点改造 |
|---|---|---|
| 框架 | MainLayout、LoginView | 侧边栏/顶栏/用户菜单；登录页全新视觉（奶紫渐变 + 波点 + 气泡卡） |
| 学生（8） | Dashboard、JobListView、MyApplicationsView、AttendanceCheckView、LeaveApplyView、WorkhourQueryView、MySalaryView | 页头、卡片、表格、状态标签、空状态 |
| 单位（9） | EmployerJobsView、EmployerApplicationsView、EmployerAttendanceView、EmployerLeavesView、WorkhourConfirmView、EmployerSalaryView、EmployerStatsView | 同上 + 结算/审核表单 |
| 管理（7） | AdminJobsView、AdminEmployersView、AdminSalaryView、AdminReputationView、AdminDisputeView、AdminStatsView | 同上 + 审核操作、统计图表配色 |
| 共用 | ReputationView、DisputeView、ChangePasswordView | 评价维度、纠纷流程 |

> 全部为纯前端样式/结构改造，后端 API、数据库、业务逻辑零改动。

---

## 5. 实施阶段（P0-P4）与验证

| 阶段 | 内容 | 对应 uicraft 工作流 | 验证 |
|---|---|---|---|
| **P0 设计系统** | `web/src/styles/theme.css`：Element Plus 变量覆盖（主色/语义色/圆角/文字/边框）+ 全局基础样式 + 波点/气泡工具类；**先截当前页面作基线** | colorize + normalize | dev 起服，登录页/工作台截图对比基线；主色/圆角/背景全站生效 |
| **P1 布局框架** | MainLayout 重设计（奶白侧边栏、胶囊选中、顶栏）；LoginView 全新视觉 | bolder + typeset + arrange | 三角色各自登录，布局/导航正常 |
| **P2 核心页精修** | 工作台（波点横幅 + 气泡统计卡）、岗位浏览/管理、工资 3 页 | arrange + delight（适度动效） | 高频页面视觉达标，交互回归 |
| **P3 批量统一** | 其余 ~15 页：页头/卡片/表格/状态标签/空状态/错误文案 | distill + ux-writing + normalize | 全页面风格一致，空状态有引导、错误有原因 |
| **P4 审查部署** | audit 技术审查（对比度/焦点/响应式/reduced motion）→ polish 打磨 → `npm run build` → 部署 101.35.239.218 → 浏览器三角色回归 | audit + polish + optimize | build 0 错误、线上走查通过 |

### 5.1 关键质量关卡（P4 前强制）

- **对比度**：正文/背景 ≥ 4.5:1、UI 组件/图标 ≥ 3:1（重点检查奶油黄标签、浅紫底文字）
- **键盘可达**：菜单、表格、弹窗 Tab 顺序完整、焦点环明显（香芋色）
- **reduced motion**：动效仅用于微交互（hover/展开），`prefers-reduced-motion` 下全部禁用
- **空状态与文案**：空列表给"行动引导"，错误给"原因 + 下一步"（如"该雇佣在此周期的结算单已存在"已达标）
- **性能**：无新增字体/图片资源，CSS 变量方案不增加运行时开销

---

## 6. 验收标准

1. `npm run build` 0 错误，产物体积不劣化
2. 三角色 21 页全部走查：样式统一、无布局错乱、响应式正常
3. 高德地图级别测试点：登录、岗位报名、考勤、工资确认、审核、统计看板
4. 与 v1.0.0 功能完全等价（纯视觉迭代）
5. 部署后生产环境抽查 3 个角色关键页面

---

## 7. 备注

- 预览稿：[紫藤·雾](design-preview/紫藤雾_工作台预览.html) / [紫罗兰·学院](design-preview/紫罗兰学院_工作台预览.html) / [暮霭·紫](design-preview/暮霭紫_工作台预览.html) / **[香芋·奶甜（选定）](design-preview/香芋奶紫_工作台预览.html)**
- 变更流：dev 分支开发 → 验收后合回 master 打 `v1.1.0`
