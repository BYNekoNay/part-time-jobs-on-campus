# 高校勤工助学管理系统 · 移动端（uni-app H5）

基于 uni-app（Vue 3 + Vite）的学生端/单位端移动界面，UI 延续「香芋·奶甜」设计语言（主色 #AE96DC）。

## 启动与测试

```bash
# 安装依赖（首次）
npm install

# H5 开发模式（浏览器模拟手机视口）
npm run dev:h5
```

- 开发地址：<http://localhost:5176/m/>
- 接口代理：`/api` → `http://127.0.0.1:8080`（需先启动后端）

## 演示账号（密码均为 123456）

| 角色 | 账号 | 说明 |
|---|---|---|
| 学生 | stu01 / stu02 / stu03 | 张明 / 李华 / 王芳 |
| 单位 | lib01 / lab01 / corp01 / office01 | 校图书馆 / 物理实验室 / 华晨科技 / 创院办公室 |

> 管理端为 PC 场景，请使用 web 端（`web/`）。

## 页面范围

- **学生端（完整）**：首页（岗位推荐 + 公告 + 快捷入口）/ 岗位列表 / 岗位详情 / 我的报名 / 雇佣记录 / 考勤打卡 / 请假 / 我的工时 / 我的工资 / 信誉与评价 / 劳动纠纷 / 消息中心 / 我的
- **单位端（核心）**：工作台 / 报名审核 / 工时确认 / 工资结算 / 我的

## 构建

```bash
npm run build:h5        # 产物输出至 mobile/dist/build/h5
```

生产环境接口地址通过 `.env.production` 的 `VITE_API_BASE` 配置（默认 `https://101.35.239.218/api/v1`）。

## 目录结构

```
src/
├── pages.json          # 页面路由（H5 底部为自定义 tabBar 组件）
├── uni.scss            # 注入全局 scss 变量（香芋·奶甜 token）
├── styles/theme.scss   # 主题变量定义
├── utils/request.js    # uni.request 封装 + token 注入 + 401 静默刷新
├── utils/auth.js       # token 存取（uni.setStorageSync）
├── utils/dict.js       # 状态字典与时间/金额格式化
├── components/         # TabBar / JobCard / EmptyState / SectionHeader 等
├── api/                # 各模块接口封装（auth/job/application/attendance/...）
└── pages/              # auth/ index/ jobs/ applications/ employments/
                        # attendance/ leave/ workhours/ salary/ reputation/
                        # dispute/ message/ notice/ profile/ employer/
```
