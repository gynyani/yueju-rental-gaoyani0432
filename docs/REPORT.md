# 悦居 · 全国租房平台 项目报告

> 课程：高级网页设计 I / Web 架构技术
> 姓名：高亚妮｜学号：24001010432｜学院：人工智能学院｜2026-11-27

## 1. 项目概述

悦居是一个面向全国 36 个城市的租房门户，包含原生多页前端、Spring Boot 后端、MySQL 数据库、Redis 缓存、复杂大模型应用和安卓 APP。项目不是“页面模板 + 假数据”，而是前后端分离的真实系统：房源、城市、小区、经纪人、资讯、行情、订单、预约、收藏、评价、AI 运行记录都落在数据库，页面通过 79 个 REST 路由读取。

当前数据规模：36 城、148 个区县、925 套在租房源、190 个小区、120 位经纪人、85 篇资讯、1776 条月度行情、190 个 POI；房源封面 190 张全部唯一（735 套无封面）。安卓 APP 与网页共用同一套页面和 `POST /api/ai/vision/analyze` 多模态接口。

## 2. 需求与范围

《高级网页设计 I》要求前台不少于 8 页、至少 5 个接口、至少 3 个实体后台 CRUD+搜索+分页、至少 6 个 JS 效果与 3 处动画、登录态保持、密码加密或图形验证码至少一项、LLM 实际调用、资源全部本地、禁止 CDN/Vue/React/jQuery/Bootstrap、根目录 `agents.md`、提示词记录不少于 10 条、源码包小于 50 MB。

《Web 架构技术》要求 Spring Boot、MyBatis/MyBatis-Plus、MySQL、Redis、Java，至少 5 张核心业务表，前后台功能匹配，并提交报告、代码与视频；答辩需要讲后台分层代码、异常、参数校验与日志。

本项目按两门课要求的并集实现：22 个页面、79 个路由、21 张表、12 个后台模块、5 个大模型功能、完整测试记录与安卓端。

## 3. 信息架构

### 3.1 租客端

| 分组 | 页面 | 说明 |
|---|---|---|
| 入口 | `index.html`、`cities.html`、`city.html` | 首页按当前城市给本城概况、房源、热门城市与租金参考；城市页 36 城总览；城市详情给区县行情与在租小区 |
| 找房 | `houses.html`、`house.html`、`compare.html` | 多维筛选、排序、分页；详情含图集、费用测算、周边 POI、预约、相似房源；最多 4 套对比 |
| 内容 | `communities.html`、`community.html`、`agents.html`、`agent.html`、`articles.html`、`article.html`、`market.html` | 小区档案、经纪人档案、资讯、行情；行情页用 Canvas 画 12 个月走势 |
| 账号 | `login.html`、`register.html`、`me.html`、`favorites.html`、`demand.html` | JWT 登录、SVG 图形验证码、个人中心、收藏、求租需求 |
| AI | `ai-advisor.html`、`ai-contract.html`、`ai-vision.html` | 选房 Agent、合同审查、Qwen3-Omni 多模态看图 |
| 后台 | `admin.html` | 11 个运营模块：仪表盘、房源、小区、经纪人、内容、订单、预约、评价、账号、需求、AI 审计 |

### 3.2 页面上下文

所有页面共享顶部导航、页脚、当前城市与城市弹层。城市切换写入 `localStorage` 与 URL 查询参数；首页、找房、小区、经纪人、资讯、行情、详情都按 `city` 过滤。详情页相似房源与上一套/下一套增加了 `city_code` 过滤，不会出现“大连房源推荐重庆房源”。

## 4. 设计系统

### 4.1 定位

设计从早期的“旅行杂志/编辑部”改为“租房工具门户”。首屏先回答“这个城市有多少套、覆盖几个区、套均租金多少”，再给搜索和筛选；不使用 56px 大衬线、非对称拼图、英文 kicker 和“本文/编辑部”式文案。

### 4.2 色板与字体

主色 `#0F6B5B`，强调 `#E6532F`，页面底 `#F4F6F8`，卡片 `#FFFFFF`，正文 `#1F2329`，分割线 `#E3E7ED`。标题用 `Songti SC / SimSun`，正文用 `Microsoft YaHei / PingFang SC`。

关键数字统一为 20px 宋体：`@font-face "Yueju Digits"` 指向本机 SimSun/Songti SC/STSong，`[data-stat]`、`.yj-price`、`.yj-city-card__stats b`、`.gao_metric b` 等选择器统一字号与 `tabular-nums`。城市卡的“套均月租 / 在租”固定两列，单位与数字同行，禁止换行。

### 4.3 布局

首页：面包屑 + 城市标题 + 城市/关键词/区县/预算搜索 + 本城概况侧栏 + 快捷入口 + 三列房源 + 右侧热门城市/租金参考/租房指南 + 全国城市图片墙 + AI 入口。详情页：首屏图集 + 价格/参数/按钮；正文左栏为小区、通勤、配套、费用、评价；右栏为预约、经纪人、位置、AI 对比。预约不再放在首屏右侧拉长整行。

### 4.4 去 AI 味

英文眉题全部隐藏；页面标题改成功能名词；登录/注册、AI 页、对比页去掉了“先说你想要怎样的生活”“租房不是找一个能睡觉的地址”“这不是一个只会回好的聊天框”等伪文学/自我说明文案。设计板与设计规范同步改为门户口径。

## 5. 前端实现

- 原生 HTML5 + CSS3 + ES6 多页应用，无 Vue/React/jQuery/Bootstrap/CDN。
- 22 个 HTML 页面，统一 `css/editorial.css` + 页面级 CSS；`js/api.js` 统一封装 Fetch、JWT、错误处理；`js/ui.js` 统一导航、卡片、Toast、弹窗；`js/city.js` 负责城市上下文。
- 交互：筛选、分页、收藏、对比、表单校验、弹窗、Tab、SSE、Canvas、URL 同步、城市弹层、图片画廊、骨架屏。
- 动画：导航收缩、卡片 hover、滚动揭示、弹窗进入、骨架微光、流式光标；均遵守 `prefers-reduced-motion`。
- 数字：全部本地 CSS 字体，不请求外部字体；`node --check` 检查全部 JS 通过。

## 6. 后端架构

```text
Controller → Service → Repository → MySQL
     ↑          ↑
  参数校验    事务/异常
     ↑
  JwtInterceptor / GlobalExceptionHandler
```

- Spring Boot 2.6.13 + Java 17 + MyBatis-Plus 3.5.2 + JdbcTemplate/NamedParameterJdbcTemplate。
- MySQL 8 默认库 `yueju_rental`；H2 只作零安装备用。
- Redis 7 缓存城市列表、首页、城市详情，键前缀 `yueju:cache:`；数据重建后手动清缓存。
- JWT + BCrypt；管理员与租客两套角色；`/admin/**` 统一拦截。
- 统一 `Result<T>`、`PageResult<T>`、`BusinessException`、`GlobalExceptionHandler`；参数校验用 Bean Validation + Service 层枚举/范围校验。
- 79 个路由覆盖 Auth / Portal / Catalog / Tenant / Admin / Upload / AI。
- 日志：`server/logs/app.out.log`；后台操作写 `operation_log`；AI 调用写 `ai_run`。

## 7. 数据库设计

21 张表：`admin`、`tenant_user`、`city`、`community`、`agent`、`house`、`house_type`、`article`、`banner`、`market_stat`、`poi`、`favorite`、`viewing_appointment`、`rent_order`、`house_comment`、`rental_demand`、`operation_log`、`ai_run`、`ai_contract_review`、`ai_knowledge_chunk`、`seed_meta`。

关键约束：

- `favorite(user_id, house_id)` 唯一；`rent_order.order_no` 唯一。
- 订单金额由后端按房源当前租金重算，不信任前端。
- 状态只接受枚举（订单 1–5、看房 1–4、需求 1–3、上下架 0–1）。
- `house.cover_img` 190 个非空值全部唯一；`community.cover_img` 190 个值全部唯一。
- 启动时 `DatabaseSequenceInitializer` 把 20 张含 `id` 表的自增序列推到 `MAX(id)+1`。
- 种子：`GlobalDataSeeder` 以 `global-v12` 为幂等标记；大连 50 套、8 区县、50 小区、50 经纪人；其余 35 城各 25 套、4 小区、2 经纪人。

## 8. 大模型应用

| 功能 | 端点 | 关键实现 | 本轮结果 |
|---|---|---|---|
| AI 选房 Agent | `POST /ai/advisor/stream` | 6 步 Agent：解析 → 召回 → 通勤/租金工具 → TF-IDF RAG → DeepSeek 流式报告 → 安全守卫 | 6 步完成，1570 字报告，4 套候选，3729 tokens，26.6s |
| 合同审查 | `POST /ai/contract/review` | 规则预筛 + 大模型逐条复核 + 合并去重 + 落库 | riskScore 85，7 条风险，8 条缺失条款，2656 tokens，10.4s |
| 口碑洞察 | `POST /admin/ai/insight` | 评价聚合 + 情感/维度抽取 + 优缺点 + 运营建议 | 需要管理员 JWT，前端后台已接入 |
| 房源文案 | `POST /admin/ai/copy` | 多风格标题 + 副标题 + 介绍 + 标签 + 目标租客 | 需要管理员 JWT，前端后台已接入 |
| 多模态看图 | `POST /ai/vision/analyze` | Qwen3-Omni 主模型 + Qwen3-VL 降级 + 结构化 JSON + token/耗时落库 | 客厅、采光良好、沙发褶皱/茶几使用痕迹；796 tokens，13.1s |

安全边界：输入长度限制、注入短语拦截、手机号/证件号脱敏、引用白名单；合同页明确“非法律意见”；API Key 只在 `server/.env`，前端与 APK 不持有。

## 9. 安卓 APP

- 包名 `com.yueju.app`，versionCode 2，versionName 1.1.0，minSdk 24，targetSdk 34，22.1 MB。
- 原生 `MainActivity` + `WebView`，加载 `file:///android_asset/web/index.html?api=...&city=dalian`；顶部“服务器”可切模拟器/真机地址。
- 资源包 22.7 MB / 270 文件：22 页、CSS/JS、155 张在用房源图、36 张城市图；不打包候选图库。
- 构建：`aapt2` + `javac` + `d8` + `zipalign` + `apksigner`；脚本 `scripts/build-apk.ps1`；详细步骤 `android/BUILD.md`。
- 修复 Windows 下 `aapt2 -A` 把 assets 写成反斜杠的问题；改为链接后以 `assets/web/...` 正斜杠写入，APK 内资源可被 `file:///android_asset` 找到。
- 签名 v2/v3 通过；本机没有 adb/模拟器，未做真机安装截图。

## 10. 测试与课程要求对照

| 要求 | 结果 |
|---|---|
| 前台 ≥8 页 | 22 页，含首页、城市、找房、详情、登录、注册、个人中心、后台等 |
| ≥5 个接口 | 79 个 REST 路由；列表、详情、搜索、城市、行情、后台、AI 齐全 |
| ≥3 实体 CRUD+搜索+分页 | 房源、租客、分类完整 CRUD；小区/经纪人/内容上下架；订单/预约/评价/需求状态流转 |
| ≥6 个 JS 效果 / ≥3 动画 | 14+ 交互；导航、卡片、弹窗、骨架、流式光标等动画 |
| 登录态保持 | JWT + localStorage；管理员/租客双角色 |
| 密码加密或验证码 | BCrypt + SVG 图形验证码 |
| LLM 实际调用 | 5 个功能；本轮 Qwen3-Omni / 合同 / Agent 均真实调用 |
| 全本地资源 | 无 CDN、无外部字体；图片与 CSS/JS 全部本地 |
| 提示词记录 ≥10 | `docs/PROMPTS.md` 12 条以上 |
| 安卓 APP | 可安装 APK，复用网页与多模态接口 |
| Spring Boot + MyBatis-Plus + MySQL + Redis | 已接入并运行 |
| ≥5 张核心表 | 20 张 |
| 报告 / 代码 / 视频 | 报告、源码、视频脚本齐全；视频需本人录制 |

测试：22/22 页面无 `pageerror`、无 4xx/5xx；925 套/190 唯一封面；社区封面 190 个唯一；后台 13 KPI 正常；APK 签名与资源路径通过。详见 `docs/TEST_REPORT.md`。

## 11. 已知边界与结论

- 36 城每城 3 套是课程演示样本，不代表真实全量挂牌。
- 地图未接高德/百度，通勤为本地 POI + 直线距离估算。
- 合同审查不是法律意见。
- 16 张网络房源图来自公开室内设计页面，仅用于课程演示，版权归原作者；`credits.json` 已记录来源。
- 演示视频需本人出镜/配音。

悦居完成了从“单城房源列表”到“全国租房门户 + 真实后端 + 多模态 AI + 安卓端”的升级，页面、数据、接口、文档与设计稿口径一致，可用于两门课的答辩演示。
