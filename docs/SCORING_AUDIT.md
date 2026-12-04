# 悦居 · 评分项自检表

> 课程：高级网页设计 I｜高亚妮｜24001010432｜2026-11-27
>
> 依据课程评分表逐条自检。自检只写能现场核对的事实；未完成项单独列出，不用“计划”冒充“已完成”。

## 1. 逐项自检

| # | 评分项 | 本项目落点 | 可核对证据 | 状态 |
|---|---|---|---|---|
| 1 | 网站总体设计 | 22 页：首页、全国城市、城市详情、找房、房源详情、小区库/详情、经纪人/详情、资讯/详情、行情、对比、AI 选房/合同/看图、收藏、求租、个人中心、后台、登录、注册；均有 viewport、charset、`lang="zh-CN"`、title | `web/*.html`；`docs/TEST_REPORT.md` 22/22 | 达标 |
| 2 | 目录结构 | `web` / `server` / `docs` / `design` / `scripts` / `android` 分层；前端资源按 `css/js/assets` 分类；首页 `web/index.html`；README 含架构、启动、账号 | 根目录；`README.md` | 达标 |
| 3 | 规范与命名 | `.editorconfig`；`docs/CODING_RULES.md`；类名 `gao_`/`yj-`，表名单数蛇形，字段驼峰；源文件头写姓名/学号/时间 | `.editorconfig`、`docs/CODING_RULES.md` | 达标 |
| 4 | 页面相似度 | 明确“参考信息架构、不复制实现与内容”；设计与实现同源；未使用安居客房源图、文案、接口 | `docs/REPORT.md`、`design/DESIGN_SPEC.md`、`DEFENSE_QA.md` Q35 | 达标 |
| 5 | 风格与美观 | 深青 `#0F6B5B` + 珊瑚 `#E6532F` + 浅灰底 `#F4F6F8`；标题宋体、正文无衬线、关键数字 20px 宋体；桌面三列、移动单列 | `web/css/editorial.css` 末尾令牌；`design/mockups/final-*.png` | 达标 |
| 6 | 图标方案 | `ui.js` 内联 SVG 图标字典；后台侧栏与操作图标；`favicon.svg`；矢量随字号缩放 | `web/js/ui.js`、`web/admin.html`、`web/assets/images/favicon.svg` | 达标 |
| 7 | 列表与详情 | 列表 3→2→1 列；详情 `house.html?id=N` 读 URL；详情字段多于列表，含图集、费用、POI、预约、相似房源 | `web/houses.html`、`web/house.html`、`web/js/house.js` | 达标 |
| 8 | JS 效果 | 17 个：筛选、分页、收藏、校验/验证码、画廊、Tab、弹窗、SSE、合同展开、Canvas、租金计算器、后台 CRUD、导航、滚动揭示、对比、内容筛选、行情切换 | `docs/JS_EFFECTS.md`、`web/js/*.js` | 达标 |
| 9 | 动画 | 7 组：导航收缩 350ms、卡片 hover 180ms、滚动揭示 700ms、弹窗 350ms、骨架 1.4s、流式光标 1.2s、风险条 450ms；尊重 `prefers-reduced-motion` | `docs/JS_EFFECTS.md`、`web/css/*.css` | 达标 |
| 10 | 数据与接口 | MySQL 8 默认，Redis 7 缓存；20 张表；79 个端点；统一 `Result` / `PageResult`；925 套、190 小区、120 经纪人、85 资讯、1776 行情 | `docs/DATABASE.md`、`docs/API.md`、`server/logs/app.out.log` | 达标 |
| 11 | 登录与注册 | 登录/注册两页；BCrypt + SVG 图形验证码；JWT 12 小时；注册自动登录；管理员/租客双角色 | `web/login.html`、`web/register.html`、`web/js/auth.js`、`AuthService` | 达标 |
| 12 | 后台管理 | 11 个面板：仪表盘 + 10 类实体；房源/租客完整 CRUD；小区/经纪人/资讯上下架；订单/预约/评价/需求状态流转；JWT + 角色拦截 | `web/admin.html`、`web/js/admin.js`、`AdminController` | 达标 |
| 13 | 图表 | 13 KPI；订单/预约趋势、订单状态环图、区域分布、AI 用量、区域行情、热门房源；Canvas 读 `/admin/overview` | `web/js/admin.js`；实测 houseTotal 155、userTotal 50、orderTotal 77、aiRuns 15 | 达标 |
| 14 | LLM 调用 | 5 个真实功能：选房 Agent、合同审查、口碑洞察、房源文案、Qwen3-Omni 多模态看图；有结构化输出、RAG、降级、审计 | `server/.../ai/`、`docs/PROMPTS.md`、`docs/TEST_REPORT.md` | 达标 |
| 15 | 开发过程记录 | 12 条提示词；API 文档逐端点示例；`DATABASE.md` 给 DDL/重建；20 张表有种子或自举数据 | `docs/PROMPTS.md`、`API.md`、`DATABASE.md`、`GlobalDataSeeder.java` | 达标 |
| 16 | 视频与报告 | 报告完整；视频脚本 2 分 05 秒、逐镜台词；**MP4 需本人录制** | `docs/REPORT.md`、`docs/VIDEO_SCRIPT.md` | 报告达标；视频待录制 |
| 17 | 项目发布 | **未完成**：当前环境没有可用 Git CLI，也没有公开托管；课程要求“Git 托管或网络发布”，需本人补做 | 待补 | 未完成 |
| 18 | 扩展技术 | SSE 六步 Agent、TF-IDF RAG、规则+模型交叉校验、Canvas 图表、Qwen3-Omni 多模态、安卓 APK、Redis 缓存 | 源码与 `docs/REPORT.md` | 有得分点 |
| 19 | 创新与实用 | 全国 36 城门户口径、190 张唯一房源封面、网页/APP 同一大模型、合同风险可落库可审计 | `README.md`、`docs/FINAL_UPGRADE.md` | 达标 |
| 20 | 项目问答 | 36 问答辩稿，覆盖 viewport、flex/grid、闭包、SSE、JWT、索引、事务、RAG、降级、安居客边界与代码定位 | `docs/DEFENSE_QA.md` | 待现场发挥 |

## 2. 两项必须本人完成

**演示视频（第 16 项）**：课程要求 MP4、本人出镜或本人语音。`docs/VIDEO_SCRIPT.md` 已给录制参数、逐镜操作与完整旁白，按 2 分 05 秒录即可。工具不能代替本人出镜。

**公开发布（第 17 项）**：需要公开可访问的 Git 仓库或网络发布地址。当前机器 PATH 中没有可用 `git.exe`，本地也没有可验证的提交历史；本轮不伪造 `git log`。若课程允许，可把源码包上传到 GitHub/Gitee 公开仓库，或在答辩前用个人账号完成初始化与推送。

## 3. 提交包

源码包要求小于 50 MB。打包时排除：

- `server/target`（40 MB 可执行 JAR）、`server/logs`、`server/data`、`server/uploads`、`server/.env`；
- `android/build`、`android/app/src/main/assets/web`（与 `web/` 重复的 22.7 MB 运行资源）、APK 文件；
- `web/assets/images/rooms`、`rooms2`（候选图库，非页面在用）、`web/assets/images/cities` 旧城市候选图；
- `design/mockups` 旧版截图，只保留 `final-*.png`。

保留：`web/` 当前 22 页与在用图片、`server/src`、`docs`、`design/design-board.html`、`DESIGN_SPEC.md`、`final-*.png`、`scripts`、`android` 源码与 `BUILD.md`、根目录 `README.md`、`agents.md`、`.editorconfig`、`.gitignore`。

本轮已重打 `yueju-rental-24001010432.zip`：423 个条目、32.8 MB，顶层单一英文目录；解压到空目录后执行 Maven `-DskipTests package` 成功生成 40,381,557 B 的 JAR。

## 4. 复核方式

| 项目 | 操作 | 期望 |
|---|---|---|
| 接口 | `GET /api/health`、`GET /api/portal/home?city=dalian` | 200，JSON `code=0` |
| 登录 | `admin / 123456`，`role=admin` | 返回 token |
| 后台鉴权 | 无 token 访问 `/api/admin/overview` | 401 |
| 页面 | 浏览器依次打开 22 页 | 无 pageerror、无 4xx/5xx |
| 唯一图 | SQL `COUNT(DISTINCT cover_img)` | house 190/190（共 925 套），community 190/190 |
| APK | `apksigner verify` | v2/v3 通过 |
| 设计板 | 打开 `design/design-board.html` | 图片全部加载，无破图 |
