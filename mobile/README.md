# 高校勤工助学管理系统 · 移动端（uni-app H5）

v1.2 迭代产物：基于 uni-app（Vue3 + Vite）的移动端，覆盖**学生端完整功能 + 单位端核心功能**，UI 延续「香芋·奶甜」设计语言，以 **H5 形式**开发与测试（浏览器模拟手机视口）。

## 快速启动

```bash
npm install
npm run dev:h5        # 开发服务，端口 5176，/api 代理到 http://127.0.0.1:8080
npm run build:h5      # 产物输出到 dist/build/h5
```

浏览器访问 `http://localhost:5176/m/`（建议 DevTools 切换为手机视口，如 375×812）。

## 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 学生 | stu01 / stu02 / stu03 | 123456 |
| 单位 | lib01 / lab01 / corp01 / office01 | 123456 |
| 管理 | admin | 123456 |

> 管理端不做移动端，请使用电脑访问 Web 端。

## 目录结构

```
mobile/src/
├── pages.json          # 路由 + 自定义 tabBar 配置
├── uni.scss            # 香芋·奶甜 scss token（全局注入）
├── styles/theme.scss   # 主题 token 与公共样式类
├── utils/
│   ├── request.js      # uni.request 封装 + JWT 注入 + 401 静默刷新 + 并发队列
│   ├── auth.js         # token / 用户信息存取
│   └── dict.js         # 状态字典与格式化工具
├── api/                # 各业务模块接口
├── components/         # TabBar / JobCard / EmptyState / SectionHeader
└── pages/
    ├── auth/login.vue          # 登录 / 注册
    ├── index/index.vue         # 学生首页
    ├── jobs/list.vue           # 岗位列表（搜索/分类/结算筛选）
    ├── jobs/detail.vue         # 岗位详情（收藏/报名）
    ├── applications/list.vue   # 我的报名（撤销/确认录用）
    ├── employments/list.vue    # 雇佣记录
    ├── message/index.vue       # 消息中心（M3 接后端）
    ├── attendance/check.vue    # 考勤打卡（M2）
    ├── salary/list.vue         # 我的工资（M2）
    └── profile/index.vue       # 我的（M2）
```

## 认证机制

- 登录：`POST /api/v1/auth/login`，双 token（access 30min / refresh 7d）存本地
- 静默刷新：请求遇 401 → 用 refresh token 换新 → 自动重放原请求；刷新期间并发请求挂队列；刷新失败才清登录态回登录页
- 角色路由：登录后按 `userType` 跳转学生/单位首页，管理端提示使用电脑访问

## 接口说明

移动端复用现有后端 API（`/api/v1` 前缀），开发环境通过 vite proxy 转发到 `http://127.0.0.1:8080`。

- 消息中心接口（`/messages`）属于 v1.2 M3 迭代，M1 阶段页面优雅降级为空态
