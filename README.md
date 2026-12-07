# 悦居 · 全国租房平台

> 《高级网页设计 I》课程大作业 · 原创原型 + 原生前端 + Spring Boot 真实后端 + 复杂大模型应用
>
> 高亚妮｜24001010432｜人工智能学院｜2026-11-27

悦居现在覆盖全国 **36 个城市、148 个区县、925 套示范房源**。每套房源使用一张不同的真实室内图，逐张记录来源与授权口径；前端是可直接演示的全国租房门户，后台是带真实数据的运营工作台，中间由 Spring Boot、MyBatis-Plus、MySQL、Redis、JWT 与七牛云 `deepseek-v4-flash` / `deepseek-v4-flash-vision-exp` 支撑；安卓 APP 复用同一套网页与同一个多模态接口。

项目没有使用 Vue / React / jQuery / Bootstrap / Element UI，也没有引用 CDN。页面全部是原生 HTML5 + CSS3 + ES6 多页应用；大模型不是陪聊窗口，而是五个有明确输入、结构化输出、业务落库与审计的功能。

逐项验收口径见 [`docs/FINAL_UPGRADE.md`](docs/FINAL_UPGRADE.md)，页面与接口细节见 [`docs/API.md`](docs/API.md)、[`docs/DATABASE.md`](docs/DATABASE.md)。

---

## 1. 快速启动

### 环境

| 工具 | 版本 / 路径 |
|---|---|
| JDK | 17+（优先读 `JAVA_HOME`；未配置时回退本机 IDEA 自带 JBR 或 PATH 中的 `java`） |
| Maven | 3.9+（优先读 PATH；未配置时回退本机 IDEA 内置 Maven） |
| MySQL | 8.0，默认库 `yueju_rental`，账号 `root/root`（可在 `application-mysql.yml` 改） |
| Redis | 7.x，`127.0.0.1:6379` |
| Node.js | 22.x（仅用于本地静态服务，不参与构建） |
| 浏览器 | Edge / Chrome，建议 1440px 宽 |

### 启动后端

```powershell
# 在项目根目录
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1
```

默认读取 `application-mysql.yml`，连接 MySQL `yueju_rental`。首次启动会自动建表，并由 `GlobalDataSeeder` 以 `global-v12` 标记重建 36 城 / 925 套 / 190 个唯一封面；H2 仅作为零安装备用方案。

### 启动前端

```powershell
node .\scripts\serve.mjs
# http://localhost:5173
```

或一键启动两端并打开浏览器：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\dev.ps1
```

### 安卓 APP

- 安装包：`yueju-android-24001010432.apk`（包名 `com.yueju.app`，版本 `1.3.1`，versionCode 5，约 31 MB）。
- 打开后点右上角“设置”，模拟器填 `http://10.0.2.2:8080/api`，真机填电脑局域网地址（本机 WLAN 为 `172.20.10.2`）；其余页面与网页一致。
- 源码、Manifest、图标与手工构建说明：`android/`、`android/BUILD.md`；构建脚本 `scripts/build-apk.ps1`（需用 `pwsh` 运行）。

### 课程提交包

- `24001010432-高亚妮.zip`：源码包，约 238 MB，顶层单一英文目录 `yueju-rental/`，包含 22 页前端、后端源码、文档、设计板、安卓源码与构建脚本。
- 已排除 `.git`、`node_modules`、`server/target`、`server/logs`、`server/data`、`server/uploads`、`server/.env`、`android/app/src/main/assets/web`（由 `scripts/prepare-app-ui.py` 从 `web/` 生成）、APK 与中间截图，解压后 `mvn -DskipTests package` 可成功构建。

### 演示账号

| 角色 | 账号 | 密码 | 入口 |
|---|---|---|---|
| 管理员 | `admin` | `123456` | `login.html` → 角色选“管理员” → `admin.html` |
| 租客 | `zhangsan` | `123456` | `login.html` → `me.html` |
| 租客 | `lisi` / `wangwu` / `chenxi` | `123456` | 同上 |

> 管理员登录请求必须带 `role: "admin"`；租客默认 `role: "tenant"`。

### 配置大模型

复制 `server/.env.example` 为 `server/.env`，填写：

```dotenv
SILICONFLOW_API_KEY=你的_key
SILICONFLOW_BASE_URL=https://api.qnaigc.com/v1/chat/completions
SILICONFLOW_MODEL=deepseek-v4-flash
SILICONFLOW_VISION_MODEL=deepseek-v4-flash-vision-exp
YUEJU_LLM_ENABLED=true
```

`.env` 已被 `.gitignore` 忽略，**不要提交真实 key**。未配置 key 时，选房 Agent 与合同审查可走确定性降级；口碑洞察、文案生成与多模态看图需要真实模型才能给出完整结果。

---

## 2. 项目结构

```text
大作业/
├─ README.md                     # 本文件：概况、运行、账号、文档索引
├─ .editorconfig                 # 项目规则：编码 / 缩进 / 换行
├─ agents.md                     # 给 agent / 答辩检查用的项目说明
├─ design/
│  ├─ DESIGN_SPEC.md             # 设计规范：色板、字体、栅格、组件、动效
│  ├─ design-board.html          # 可浏览的设计板（设计稿 + 标注）
│  └─ mockups/                   # 1440px 页面截图
├─ docs/
│  ├─ API.md                     # 接口文档（请求 / 响应示例、SSE、鉴权）
│  ├─ DATABASE.md                # 数据库文档（20 表、ER、重建、种子数据）
│  ├─ PROMPTS.md                 # 大模型提示词记录（12 条以上）
│  ├─ JS_EFFECTS.md              # JS 交互与 CSS 动画说明
│  ├─ TEST_REPORT.md             # 真实测试记录（接口 / 浏览器 / 截图）
│  ├─ REPORT.md                  # 课程项目报告（可直接转 Word/PDF）
│  ├─ FINAL_UPGRADE.md           # 本轮全国化 / 去 AI 味 / 安卓 / 多模态验收
│  ├─ CODING_RULES.md            # 命名、注释、分层、提交约定
│  ├─ DEFENSE_QA.md              # 答辩问答准备
│  ├─ SCORING_AUDIT.md           # 按课程评分表逐条自检
│  └─ VIDEO_SCRIPT.md            # 1–3 分钟演示视频脚本
├─ scripts/
│  ├─ serve.mjs                  # 零依赖静态服务
│  ├─ start-api.ps1              # 启动 / 重建后端
│  ├─ build-apk.ps1              # 无 Gradle 的 APK 构建脚本
│  └─ dev.ps1                    # 一键启动前后端
├─ server/                       # Spring Boot 2.6.13 后端
│  ├─ pom.xml
│  ├─ .env.example
│  └─ src/main/
│     ├─ java/com/yueju/
│     │  ├─ ai/                  # client / agent / rag / contract / insight / copy / vision
│     │  ├─ common/              # Result / PageResult / 异常
│     │  ├─ config/              # JWT / 拦截器 / LLM / 序列校正 / 数据自举
│     │  ├─ controller/          # Auth / Portal / Tenant / Admin / Catalog / Upload
│     │  ├─ repository/          # JdbcTemplate + NamedParameterJdbcTemplate
│     │  ├─ service/             # 认证、房源、订单、后台、内容目录、验证码
│     │  ├─ model/ dto/ util/
│     │  └─ YuejuApplication.java
│     └─ resources/
│        ├─ db/schema.sql        # 20 张表（含城市 / 小区 / 经纪人 / 行情 / 种子标记）
│        ├─ db/data.sql          # 基础演示数据
│        ├─ data/                # cities.json、room-images.txt
│        ├─ knowledge/           # 大连租房 FAQ（用于 RAG）
│        └─ prompts/             # 线上提示词
└─ web/                          # 原生多页前端（22 个页面）
   ├─ index.html / cities.html / city.html / houses.html / house.html
   ├─ communities.html / community.html / agents.html / agent.html
   ├─ articles.html / article.html / market.html / compare.html
   ├─ ai-advisor.html / ai-contract.html / ai-vision.html
   ├─ favorites.html / demand.html / me.html
   ├─ admin.html / login.html / register.html
   ├─ css/  js/  assets/
```

前后端完全分离：`web/` 只通过 `http://localhost:8080/api` 访问后端；后端不渲染 HTML。前端资源按 `css / js / assets` 分类，页面文件全部使用英文短名。

---

## 3. 功能地图

### 3.1 租客端

| 页面 | 核心能力 |
|---|---|
| `index.html` | 城市/关键词/区县/预算搜索、本城概况、快捷入口、三列房源、热门城市、租金参考、全国城市图片墙、AI 入口 |
| `cities.html` | 36 城总览、区域筛选、城市图片、套均月租 / 在租套数、区县链接 |
| `city.html` | 单城详情：区县租金、城市行情、在租小区与经纪人 |
| `houses.html` | 关键词 / 区域 / 小区 / 户型 / 租金 / 地铁 / 朝向 / 装修 / 电梯 / 标签筛选，四种排序，分页，骨架屏，卡片对比 |
| `house.html` | `?id=` 详情加载、画廊、小区卡、经纪人卡、周边 POI、费用测算、相似房源、评价、预约、收藏与对比 |
| `communities.html` | 190 个小区分页、区域 chips、关键词、均价/建成年代排序、在租套数 |
| `community.html` | 小区档案、指标、12 个月租金走势（Canvas）、在租房源 |
| `agents.html` | 120 位经纪人分页、区域筛选、评分/从业/在租字段 |
| `agent.html` | 经纪人档案、服务承诺、其维护的在租房源 |
| `articles.html` | 85 篇资讯分页、分类、关键词、封面特稿 |
| `article.html` | 正文分段、阅读量、标签、同分类推荐 |
| `market.html` | 城市/区域均价、1776 条月度记录、Canvas 走势、区域排行与明细表 |
| `compare.html` | 最多 4 套房源逐项对比、差异高亮、本地持久化、清空 |
| `ai-advisor.html` | 六步 Agent：需求结构化 → 召回 → 通勤/租金工具 → RAG → 流式报告 → 安全校验 |
| `ai-contract.html` | 合同粘贴/上传、规则预筛 + 大模型逐条审查、风险分、缺失条款、谈判建议 |
| `ai-vision.html` | 上传室内图，调用 Qwen3-Omni 输出房间类型、采光、家具、瑕疵、适合人群与建议租金 |
| `favorites.html` | 收藏列表、取消收藏、空状态、跳详情 |
| `demand.html` | 求租需求发布、预算/区域/户型/入住时间、我的需求 |
| `me.html` | 租客档案、统计、订单/看房/评价/设置 4 个 Tab、取消订单、改资料、改密码 |
| `login.html` | 租客/管理员角色切换、演示账号填充、密码显隐、JWT 保持 |
| `register.html` | SVG 图形验证码、用户名/手机号/密码校验、注册后自动登录 |

### 3.2 管理端

`admin.html` 为固定侧栏工作台，包含 11 个模块：

1. **仪表盘**：13 个 KPI、订单/预约双折线与订单状态环图（Canvas 绘制）、区域分布、AI 用量条形图、区域行情快照、热门房源榜，全部读 `/admin/overview` 真实数据。
2. **房源管理**：列表、搜索、分页、增删改、上下架、封面预览、弹窗表单；房源分类管理弹窗支持分类的增删改查、搜索与分页。
3. **小区库**：190 条小区列表、搜索、分页、上下架；下架后前台小区库不再展示。
4. **经纪人**：120 条经纪人列表、搜索、分页、停用/恢复；与前台经纪人页同源。
5. **内容管理**：85 篇文章按分类/状态/关键词检索，发布/下架/删除。
6. **租房订单**：状态流转、删除、搜索。
7. **看房预约**：确认、完成、取消。
8. **评价审核**：显示/隐藏、删除。
9. **租客账号**：增删改、启用/禁用、重置资料。
10. **求租需求**：状态流转、删除。
11. **AI 运营审计**：调用记录、token/耗时、RAG 知识库、房源口碑洞察、房源文案生成。

---

## 4. 复杂大模型设计

| 功能 | 端点 | 复杂度 | 产物 |
|---|---|---|---|
| AI 选房 Agent | `POST /ai/advisor/stream` | 6 步工具链 + SSE 流式 + RAG + 结构化槽位 + 安全守卫 | 约 1000 字选房报告、候选卡、引用编号、运行审计 |
| 合同风险审查 | `POST /ai/contract/review` | 规则引擎 + 大模型交叉校验 + 风险分 + 条款定位 | 6 类风险、缺失条款、谈判建议、落库 |
| 房源口碑洞察 | `POST /admin/ai/insight` | 评价聚合 + 情感/维度抽取 + 优缺点 + 运营建议 | 口碑分、情感、方面、优点/缺点、建议 |
| 房源文案生成 | `POST /admin/ai/copy` | 多风格标题 + 副标题 + 介绍 + 标签 + 目标租客 | 可直接回填房源的文案包 |
| 多模态看图 | `POST /ai/vision/analyze` | 图片编码 / URL 传入 + Qwen3-Omni 结构化 JSON + 失败降级 Qwen3-VL | 房间类型、采光、家具、瑕疵、建议租金、token/耗时 |

关键工程点：

- **不是单轮 chat**：选房 Agent 有明确的 `parse → search → commute/rent_estimate → rag → report → guard` 六步轨迹，前端逐步点亮。
- **结构化输出**：解析、合同、洞察、文案、看图均要求严格 JSON；`AiGuard.extractJson()` 负责剥代码块、括号修复与失败兜底。
- **流式体验**：`text/event-stream` 推送 `step` / `token` / `result` / `error` / `done`，SSE 连接 180 秒超时、单次模型请求 75 秒超时；报告逐字出现，候选卡与知识引用在结束后补齐。
- **RAG 可控**：本地 `dalian-rental-faq.md` 切成 15 个 chunk，TF-IDF 检索；报告只允许引用候选房源与命中的知识片段。
- **审计落库**：每次调用写 `ai_run`，记录 feature、model、prompt_version、tokens、latency、status、trace_json；合同额外写 `ai_contract_review`。
- **安全边界**：输入长度限制、注入短语拦截、手机号/证件号脱敏、引用白名单；合同页明确“非法律意见”。

---

## 5. 技术栈

| 层 | 技术 |
|---|---|
| 前端 | HTML5、CSS3（Flex/Grid、自定义属性、`clamp()`、媒体查询、`prefers-reduced-motion`）、ES6+（模块化 IIFE、async/await、Fetch、SSE、Canvas 2D） |
| 后端 | Spring Boot 2.6.13（Java 17）、Spring MVC、Bean Validation、MyBatis-Plus 3.5.2、JWT（jjwt）、BCrypt、JdbcTemplate |
| 数据库 | MySQL 8（默认运行库）；H2 文件库作为零安装备用 |
| 缓存 | Redis 7，城市列表 / 首页 / 城市详情缓存，键前缀 `yueju:cache:` |
| 大模型 | 七牛云 OpenAI 兼容接口（`api.qnaigc.com`）；文本 `deepseek-v4-flash`；多模态 `deepseek-v4-flash-vision-exp`，降级 `deepseek-v4-flash` |
| 测试 | PowerShell `Invoke-RestMethod`、Playwright Core + 本机 Chrome |
| 运维 | PowerShell 启动脚本、零依赖 Node 静态服务、日志文件 |

---

## 6. 课程要求对照（速查）

| 评分项 | 本项目落点 |
|---|---|
| 页面数量 / 基础结构 | 22 页：首页、城市总览/详情、房源列表/详情、小区列表/详情、经纪人列表/详情、资讯列表/详情、行情、对比、登录、注册、收藏、需求、个人中心、3 个 AI 页、后台；全部有 viewport |
| 目录结构 / README | 前后端分离；`css/js/assets` 分类；本 README |
| 项目规范 | `.editorconfig`、`docs/CODING_RULES.md`、所有源码含姓名/学号/time 头注释 |
| 原创原型 | 原创“海风旧纸”视觉；`design/mockups` 页面截图 + `design/DESIGN_SPEC.md` + `design-board.html` |
| 列表 / 详情 | 房源、小区、经纪人、资讯四组列表 + 详情；`houses.html` 自适应网格；详情内容多于列表 |
| JS 效果 ≥6 | 筛选、分页、收藏、对比、表单校验、弹窗确认、Tab、SSE 报告、Canvas 图表、URL 同步等 14+；见 `docs/JS_EFFECTS.md` |
| 动画 ≥3 | 导航收缩、Hero 淡入、滚动揭示、骨架微光、后台面板淡入、流式光标；标注时长/缓动 |
| 真实数据库 / 接口 | MySQL 21 表 + 925 房源/190 小区/120 经纪人/295 资讯/1776 行情/190 POI；84 个 REST 端点；统一 `Result`；见 `docs/24001010432-高亚妮-interface.md` |
| 登录 / 注册 | JWT + BCrypt + SVG 图形验证码 + 注册自动登录 |
| 后台 ≥3 实体 CRUD | 房源、租客、分类完整增删改查；小区/经纪人/内容上下架或删除；订单、预约、评价、需求列表/搜索/分页/状态流转；`/admin/**` JWT 拦截 |
| 图表 | 仪表盘 13 KPI + 2 个 Canvas 图表 + 区域与 AI 用量条形图 + 区域行情表；前台另有小区走势与全市行情 Canvas |
| LLM 调用 | 五个真实功能，均可运行；提示词、效果、审计齐全 |
| 开发过程记录 | `docs/24001010432-高亚妮-prompt.md`（12 条，含提示词全文与版本）、`docs/24001010432-高亚妮-interface.md`、`docs/24001010432-高亚妮-database.md`、`docs/TEST_REPORT.md` |
| 项目报告 / 视频 | `docs/REPORT.md`、`docs/VIDEO_SCRIPT.md`（视频需本人配音录制） |
| 扩展技术 | SSE、RAG、JWT、Canvas、Agent 工具链、序列校正、AI 审计、本地对比存储、多模态看图 |
| 安卓 APP | 可安装 APK，WebView 复用网页与同一 `/ai/vision/analyze` 接口 |

---

## 7. 文档索引

- [接口文档](docs/24001010432-高亚妮-interface.md)（84 个接口，含真实响应示例）
- [数据库文档](docs/24001010432-高亚妮-database.md)（21 表、执行顺序、测试数据、JSON 结构）
- [提示词记录](docs/24001010432-高亚妮-prompt.md)（12 条，含全文与版本）
- [设计规范](design/DESIGN_SPEC.md)
- [设计板](design/design-board.html)
- [本轮升级验收](docs/FINAL_UPGRADE.md)
- [JS 效果与动画](docs/JS_EFFECTS.md)
- [测试记录](docs/TEST_REPORT.md)
- [项目报告](docs/REPORT.md)
- [编码规范](docs/CODING_RULES.md)
- [答辩问答](docs/DEFENSE_QA.md)
- [评分项自检](docs/SCORING_AUDIT.md)
- [演示视频脚本](docs/VIDEO_SCRIPT.md)

---

## 8. 数据与重置

- 种子数据：36 城、148 区县、925 套房源、190 个小区、120 位经纪人、85 篇资讯、1776 条月度行情、190 个 POI；租客侧 50 位用户、50 笔订单、50 条看房预约、50 条评价、50 条收藏。
- 925 套房源中 190 套有封面且全部唯一：`SELECT COUNT(cover_img), COUNT(DISTINCT cover_img) FROM house` 返回 `190, 190`；其余 735 套 `cover_img` 为空。
- 封面池 `server/src/main/resources/data/room-images.txt` 共 218 张（162 张 AI 生成 + 56 张端正的 Commons 旧图），按户型分配：大连 15 张，其余 35 城各 5 张，共用 190 张；`credits.json` 218 条。配套图 `detail-images.txt` 14 张，来源见 `web/assets/images/details/credits.json`。
- 启动时 `GlobalDataSeeder` 以 `seed_meta.global-v11` 为幂等标记；分城市判断，半途失败后不会重复插入。
- 重置数据库：停止后端 → 删除 MySQL 库并重新创建 `yueju_rental` → 启动后端，`schema.sql` 会重建表，`GlobalDataSeeder` 会重新自举数据。
- 上传文件落 `server/uploads`，已被忽略。

---

## 9. 已知边界

- 演示视频需要本人出镜或本人语音讲解；仓库提供逐镜脚本（`docs/VIDEO_SCRIPT.md`）与页面顺序，未代录人声。
- 房源地图已接入高德 JS API 2.0（`web/js/house-map.js`，Key 在 `web/js/config.js`）；周边 POI 的经纬度为演示坐标，距离按直线估算，未接驾车/公交路线规划，页面已标注“估算/示意”。
- 合同审查为辅助工具，不构成法律意见；正式签约建议咨询执业律师。
- APK 为课程演示签名，未上架应用商店；已在 MuMu 模拟器（1440×2560）安装并跑通首页、找房列表、详情页。
- 房源图片来自项目内的 Wikimedia Commons 素材与公开室内示意图，逐张记录许可证；`credits.json` 记录来源页与作者。

---

## 10. 提交物清单（附录 B 对照）

| 序号 | 提交物 | 本项目文件 | 状态 |
| --- | --- | --- | --- |
| 1 | 源码包 | `24001010432-高亚妮.zip`（238 MB，单层 `yueju-rental/`，无 node_modules/target/.env） | ✅ 已生成 |
| 2 | 项目说明 + agents.md | 根目录 `README.md`、`agents.md` | ✅ |
| 3 | 提示词记录（≥10 条） | `docs/24001010432-高亚妮-prompt.md`（12 条，含时间/全文/模型/产出与修改） | ✅ |
| 4 | 接口文档 | `docs/24001010432-高亚妮-interface.md`（84 个接口，全部带真实响应示例） | ✅ |
| 5 | 数据库文档 | `docs/24001010432-高亚妮-database.md`（21 表、执行顺序、每表测试数据、JSON 结构） | ✅ |
| 6 | 数据库导出 | `docs/24001010432-高亚妮.sql`（MySQL 全量导出）、`docs/24001010432-高亚妮.json`（同结构 JSON） | ✅ |
| 7 | 演示视频 | `docs/VIDEO_SCRIPT.md` 逐镜脚本；成片需本人录制旁白（1–3 分钟） | ⚠️ 待录制 |
| 8 | 项目报告 | `E:\hight  page\大作业报告\24001010432-高亚妮.docx` 与同名 PDF（62 页 / 66 图） | ✅ |
| 9 | 发布链接 | Gitee `https://gitee.com/gaoyanigikx/yueju-rental-0432-gyn`、GitHub `https://github.com/gynyani/yueju-rental-gaoyani0432` | ✅ |

> 仓库名按课程“姓名全拼 + 学号后 4 位”建议应为 `gaoyani0432`；Gitee 远端已是 `yueju-rental-gaoyani0432` 的重定向地址，报告与 README 中统一写作该地址，如需完全合规可在 Gitee 仓库设置里改名，历史提交不受影响。

## 11. 防扣分自查（附录 A 对照）

| 常见错误 | 本项目自查结果 |
| --- | --- |
| 提交 node_modules | 项目无 node 依赖，`scripts/serve.mjs` 是零依赖静态服务；zip 打包脚本额外排除依赖与构建产物 |
| 使用 CDN、Vue、jQuery 等 | 全部原生 HTML/CSS/ES6，无任何 CDN 外链；`grep` 可验证页面只有本地 `css/`、`js/` 引用 |
| 详情页未用 URL 传参 | `house.html?id=`、`community.html?id=`、`agent.html?id=`、`article.html?id=` 均从 `location.search` 取 id 再请求接口 |
| 图表数据写死 | 仪表盘 KPI 来自 `/admin/overview`，行情 Canvas 来自 `/portal/market`，小区走势来自小区接口；报告 2.2.4 附 Network 面板截图 |
| 未登录可直接进入后台 | `/admin/**` 由 `AuthInterceptor` 校验 JWT + role=admin，未登录访问 `admin.html` 会被跳回登录页 |
| 用带文字截图充当页面图片 | 报告 2.1 章每页均给出“设计稿原图 + 真实项目截图”成对呈现，佐证图全部来自浏览器实测 |
| 提示词记录不足 10 条 | 12 条，第一人称时间线，含提示词全文与版本号 |
| 中文文件名或目录名 | 代码目录、页面、资源全部英文短名；仅提交物文件按“学号-姓名”中文要求命名 |
| 缺少 agents.md | 根目录 `agents.md` 已建立并持续更新 |

---

© 2026 悦居 YUEJU · 课程演示项目 · 高亚妮 24001010432

