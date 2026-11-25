# 悦居 · 大连租房平台

> 《高级网页设计 I》课程大作业 · 原创原型 + 原生前端 + Spring Boot 真实后端 + 复杂大模型应用
>
> 高亚妮｜24001010432｜人工智能学院｜2026-11-25

悦居是一个面向大连租客的租房决策平台。它不只做“房源列表 + 详情页”，而是把**找房、算通勤、查合同、看口碑、写房源文案**串成一条完整链路：前台是可演示的租房网站，后台是带真实数据的运营工作台，中间由 Spring Boot、H2/MySQL、JWT、SSE 与 DeepSeek-V4-Flash 支撑。

项目没有使用 React / Vue / Element UI 等框架或模板，所有页面均为原生 HTML5 + CSS3 + ES6+ 多页应用；大模型不是“陪聊窗口”，而是四个有明确输入、结构化输出、业务落库与审计的复杂功能。

---

## 1. 快速启动

### 环境

| 工具 | 版本 / 路径 |
|---|---|
| JDK | 17（本机 `E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\jbr`） |
| Maven | 3.9+（本机 IDEA 内置 Maven） |
| Node.js | 22.x（仅用于本地静态服务，不参与构建） |
| 浏览器 | Edge / Chrome，建议 1440px 宽 |

### 启动后端

```powershell
# 在项目根目录
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1 -Rebuild
```

首次启动会自动建 H2 文件库、执行 `schema.sql` / `data.sql` 种子数据，并在 `http://localhost:8080/api` 提供服务。数据库文件位于 `server/data/yueju.mv.db`。

### 启动前端

```powershell
node .\scripts\serve.mjs
# http://localhost:5173
```

或一键启动两端并打开浏览器：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\dev.ps1
```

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
SILICONFLOW_BASE_URL=https://api.siliconflow.cn/v1/chat/completions
SILICONFLOW_MODEL=deepseek-ai/DeepSeek-V4-Flash
YUEJU_LLM_ENABLED=true
```

`.env` 已被 `.gitignore` 忽略，**不要提交真实 key**。未配置 key 时，选房 Agent 与合同审查可走确定性降级；后台的口碑洞察、文案生成需要真实模型才能给出完整结果。

---

## 2. 项目结构

```text
大作业/
├─ README.md                     # 本文件：概况、运行、账号、文档索引
├─ .editorconfig                 # 项目规则：编码 / 缩进 / 换行
├─ design/
│  ├─ DESIGN_SPEC.md             # 设计规范：原型、色彩、字体、栅格、组件、动效
│  ├─ design-board.html          # 可浏览的设计板（设计稿 + 标注）
│  └─ mockups/                   # 17 张 1440px 高保真页面截图
├─ docs/
│  ├─ API.md                     # 接口文档（请求 / 响应示例、SSE、鉴权）
│  ├─ DATABASE.md                # 数据库文档（14 表、ER、重建、种子数据）
│  ├─ PROMPTS.md                 # 大模型提示词记录（12 条）
│  ├─ JS_EFFECTS.md              # JS 交互与 CSS 动画说明
│  ├─ TEST_REPORT.md             # 真实测试记录（接口 / 浏览器 / 截图）
│  ├─ REPORT.md                  # 课程项目报告（可直接转 Word/PDF）
│  ├─ CODING_RULES.md            # 命名、注释、分层、提交约定
│  ├─ DEFENSE_QA.md              # 答辩问答准备
│  └─ VIDEO_SCRIPT.md            # 1–3 分钟演示视频脚本
├─ scripts/
│  ├─ serve.mjs                  # 零依赖静态服务
│  ├─ start-api.ps1              # 启动 / 重建后端
│  └─ dev.ps1                    # 一键启动前后端
├─ server/                       # Spring Boot 3.0.6 后端
│  ├─ pom.xml
│  ├─ .env.example
│  └─ src/main/
│     ├─ java/com/yueju/
│     │  ├─ ai/                  # client / agent / rag / contract / insight / copy / guard
│     │  ├─ common/              # Result / PageResult / 异常
│     │  ├─ config/              # JWT / 拦截器 / LLM / 序列校正
│     │  ├─ controller/          # Auth / Portal / Tenant / Admin / Upload
│     │  ├─ repository/          # JdbcTemplate + NamedParameterJdbcTemplate
│     │  ├─ service/             # 认证、房源、订单、后台、验证码
│     │  ├─ model/ dto/ util/
│     │  └─ YuejuApplication.java
│     └─ resources/
│        ├─ db/schema.sql        # 14 张表
│        ├─ db/data.sql          # 18 套房源 + 4 租客 + 订单/预约/评价/需求/日志
│        ├─ knowledge/           # 大连租房 FAQ（15 节，用于 RAG）
│        ├─ prompts/             # 5 个线上提示词
│        └─ application.yml
└─ web/                          # 原生多页前端（11 个页面）
   ├─ index.html / houses.html / house.html
   ├─ ai-advisor.html / ai-contract.html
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
| `index.html` | 品牌首页、区域探索、精选房源、数据统计、AI 能力入口 |
| `houses.html` | 关键词 / 区域 / 户型 / 租金 / 地铁 / 标签筛选，四种排序，分页，骨架屏 |
| `house.html` | `?id=` 详情加载、画廊、相似房源、评价、收藏、预约看房、在线申请 |
| `ai-advisor.html` | 六步 Agent：需求结构化 → 召回 → 通勤/租金工具 → RAG → 流式报告 → 安全校验 |
| `ai-contract.html` | 合同粘贴/上传、规则预筛 + 大模型逐条审查、风险分、缺失条款、谈判建议 |
| `favorites.html` | 收藏列表、取消收藏、空状态、跳详情 |
| `demand.html` | 求租需求发布、预算/区域/户型/入住时间、我的需求 |
| `me.html` | 租客档案、4 个统计、订单/看房/评价/设置 4 个 Tab、取消订单、改资料、改密码 |
| `login.html` | 租客/管理员角色切换、演示账号填充、密码显隐、JWT 保持 |
| `register.html` | SVG 图形验证码、用户名/手机号/密码校验、注册后自动登录 |

### 3.2 管理端

`admin.html` 为固定侧栏工作台，包含 8 个模块：

1. **仪表盘**：10 个 KPI、订单/预约趋势、区域分布、户型分布、订单状态、AI 用量、热门房源，全部由接口真实数据驱动 Canvas 图表。
2. **房源管理**：列表、搜索、分页、增删改、上下架、封面预览、弹窗表单。
3. **租房订单**：状态流转、删除、搜索。
4. **看房预约**：确认、完成、取消。
5. **评价审核**：显示/隐藏、删除。
6. **租客账号**：增删改、启用/禁用、重置资料。
7. **求租需求**：状态流转、删除。
8. **AI 运营审计**：调用记录、token/耗时、RAG 知识库、房源口碑洞察、房源文案生成。

---

## 4. 复杂大模型设计（四个真实功能）

| 功能 | 端点 | 复杂度 | 产物 |
|---|---|---|---|
| AI 选房 Agent | `POST /ai/advisor/stream` | 6 步工具链 + SSE 流式 + RAG + 结构化槽位 + 安全守卫 | 约 1000 字选房报告、2 张候选、引用编号、运行审计 |
| 合同风险审查 | `POST /ai/contract/review` | 规则引擎 + 大模型交叉校验 + 风险分 + 条款定位 | 6 类风险、缺失条款、谈判建议、落库 |
| 房源口碑洞察 | `POST /admin/ai/insight` | 评价聚合 + 情感/维度抽取 + 优缺点 + 运营建议 | 口碑分、情感、方面、优点/缺点、建议 |
| 房源文案生成 | `POST /admin/ai/copy` | 多风格标题 + 副标题 + 介绍 + 标签 + 目标租客 | 可直接回填房源的文案包 |

关键工程点：

- **不是单轮 chat**：选房 Agent 有明确的 `parse → search → commute/rent_estimate → rag → report → guard` 六步轨迹，前端逐步点亮。
- **结构化输出**：解析、合同、洞察、文案均要求严格 JSON；`AiGuard.extractJson()` 负责剥代码块、括号修复与失败兜底。
- **流式体验**：`text/event-stream` 推送 `step` / `token` / `result` / `error` / `done`，180 秒超时；报告逐字出现，候选卡与知识引用在结束后补齐。
- **RAG 可控**：本地 `dalian-rental-faq.md` 切成 15 个 chunk，TF-IDF 检索；报告只允许引用候选房源与命中的知识片段。
- **审计落库**：每次调用写 `ai_run`，记录 feature、model、prompt_version、tokens、latency、status、trace_json；合同额外写 `ai_contract_review`。
- **安全边界**：输入长度限制、注入短语拦截、手机号/证件号脱敏、引用白名单；合同页明确“非法律意见”。

---

## 5. 技术栈

| 层 | 技术 |
|---|---|
| 前端 | HTML5、CSS3（Flex/Grid、自定义属性、`clamp()`、媒体查询、`prefers-reduced-motion`）、ES6+（模块化 IIFE、async/await、Fetch、SSE、Canvas 2D） |
| 后端 | Spring Boot 3.0.6、Spring MVC、Bean Validation、JWT（jjwt）、BCrypt、JdbcTemplate / NamedParameterJdbcTemplate |
| 数据库 | H2 文件库（MySQL 兼容模式）；提供 `application-mysql.yml` 可切 MySQL 8 |
| 大模型 | SiliconFlow OpenAI 兼容接口，`deepseek-ai/DeepSeek-V4-Flash` |
| 测试 | PowerShell `Invoke-RestMethod`、Playwright Core + 系统 Edge |
| 运维 | PowerShell 启动脚本、零依赖 Node 静态服务、日志文件 |

---

## 6. 课程要求对照（速查）

| 评分项 | 本项目落点 |
|---|---|
| 页面数量 / 基础结构 | 11 页：首页、列表、详情、登录、注册、收藏、需求、个人中心、两个 AI 页、后台；全部有 viewport |
| 目录结构 / README | 前后端分离；`css/js/assets` 分类；本 README |
| 项目规范 | `.editorconfig`、`docs/CODING_RULES.md`、所有源码含姓名/学号/time 头注释 |
| 原创原型 | 原创“海风旧纸”视觉；`design/mockups` 17 张 + `design/DESIGN_SPEC.md` + `design-board.html`；报告中说明原型路径 |
| 列表 / 详情 | `houses.html` 自适应网格；`house.html?id=` 通过 URL 参数加载，详情内容多于列表 |
| JS 效果 ≥6 | 筛选、分页、收藏、表单校验、弹窗确认、Tab、SSE 报告、Canvas 图表、URL 同步等 10+；见 `docs/JS_EFFECTS.md` |
| 动画 ≥3 | 导航收缩、Hero 淡入、滚动揭示、骨架微光、后台面板淡入、流式光标；标注时长/缓动 |
| 真实数据库 / 接口 | H2 14 表 + 18 房源种子；60+ REST 端点；统一 `Result`；见 `docs/API.md` |
| 登录 / 注册 | JWT + BCrypt + SVG 图形验证码 + 注册自动登录 |
| 后台 ≥3 实体 CRUD | 房源、租客、订单、预约、评价、需求、分类；含搜索/分页；`/admin/**` JWT 拦截 |
| 图表 | 后台 6 类 Canvas 图表，全部读 `/admin/overview` |
| LLM 调用 | 四个真实功能，均可运行；提示词、效果、审计齐全 |
| 开发过程记录 | `docs/PROMPTS.md`（12 条）、`docs/API.md`、`docs/DATABASE.md`、`docs/TEST_REPORT.md` |
| 项目报告 / 视频 | `docs/REPORT.md`、`docs/VIDEO_SCRIPT.md`（视频需本人配音录制） |
| 扩展技术 | SSE、RAG、JWT、Canvas、Agent 工具链、序列校正、AI 审计 |

---

## 7. 文档索引

- [设计规范](design/DESIGN_SPEC.md)
- [设计板](design/design-board.html)
- [接口文档](docs/API.md)
- [数据库文档](docs/DATABASE.md)
- [提示词记录](docs/PROMPTS.md)
- [JS 效果与动画](docs/JS_EFFECTS.md)
- [测试记录](docs/TEST_REPORT.md)
- [项目报告](docs/REPORT.md)
- [编码规范](docs/CODING_RULES.md)
- [答辩问答](docs/DEFENSE_QA.md)
- [演示视频脚本](docs/VIDEO_SCRIPT.md)

---

## 8. 数据与重置

- 种子数据：18 套房源、4 位租客、27 笔订单、18 条预约、24 条评价、6 条需求、8 条日志、18 个 POI、15 条知识 chunk。
- 测试新增数据从 id 19 起；启动时 `DatabaseSequenceInitializer` 会把 14 张表的自增序列推到 `MAX(id)+1`，避免 `data.sql` 与真实 AI 记录冲突。
- 重置数据库：停止后端 → 删除 `server/data/yueju.mv.db` → 重新启动。`spring.sql.init.mode=always` 会重建表并导入种子数据。
- 上传文件落 `server/uploads`，已被忽略。

---

## 9. 已知边界

- 演示视频需要本人出镜或本人语音讲解；仓库提供逐镜脚本与页面顺序，未代录人声。
- 高德/百度地图未接入，通勤分钟数由本地 POI 与直线距离估算，页面已标注“估算”。
- 合同审查为辅助工具，不构成法律意见；正式签约建议咨询执业律师。
- H2 适合课程演示；生产可切换 `application-mysql.yml` 并配置 MySQL 8。

---

© 2026 悦居 YUEJU · 课程演示项目 · 高亚妮 24001010432
