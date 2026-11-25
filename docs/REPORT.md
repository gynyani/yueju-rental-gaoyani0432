# 悦居 · 大连租房平台 项目报告

> 课程：高级网页设计 I
> 姓名：高亚妮
> 学号：24001010432
> 学院：人工智能学院
> 时间：2026-11-25
> 项目路径：`E:\hight  page\大作业`

---

## 摘要

“悦居”是一个面向大连租客的租房决策平台。项目把两个原有练习项目的能力融合为一条完整链路：前台用原生 HTML5、CSS3、ES6+ 构建 11 个多页页面，完成找房、筛选、详情、收藏、预约、订单、求租与个人中心；后台用 Spring Boot 3 + H2 提供 14 张表、60 余个 REST 接口与 7 类实体的增删改查；大模型部分接入 DeepSeek-V4-Flash，实现了 AI 选房 Agent、合同风险审查、房源口碑洞察、房源文案生成四个真实功能，并用 SSE 流式输出、RAG 知识检索、结构化 JSON、AI 运行审计与安全守卫保证可演示、可解释、可追溯。

项目的设计选择“原创原型”路线：以大连的海风、旧码头与纸质旅行杂志为视觉来源，建立纸色、墨绿、珊瑚、衬线标题的设计系统；17 张 1440px 高保真截图、设计规范与可浏览设计板共同构成设计交付。最终系统在本地真实运行，接口、数据库、AI 调用、浏览器页面均通过验收。

**关键词**：原生前端；Spring Boot；大模型；Agent；SSE；RAG；租房平台；原创原型

---

## 1. 选题背景与意义

租房是一个典型的高信息密度决策：租客要在预算、通勤、户型、采光、地铁、合同条款之间做取舍。常见租房网站把信息堆成卡片，真正影响决策的“通勤要多久”“这份合同哪里有问题”“这条评价是真是假”仍要用户自己判断。

大连的租房场景又有明显的地域性：星海广场、西安路、东港、软件园、金石滩的通勤与租金差异很大，海景房还要面对冬季海风、潮湿等真实取舍。项目选择“大连”作为城市样本，不是为了做一个全国通用模板，而是把本地知识写进数据、通勤估算与 RAG 知识库，让推荐有城市依据。

因此，悦居的目标不是“再做一个房源列表”，而是把租房决策拆成五步：

1. **理解生活**：用自然语言说出预算、区域、通勤、生活方式。
2. **筛选**：用结构化条件快速缩小范围。
3. **计算**：把通勤、押金、租期、总支出算清楚。
4. **验证**：看评价、看合同风险、看房东/房源的真实信息。
5. **签约**：预约看房、提交申请、进入订单状态流转。

大模型在这五步中承担“理解、解释、审查、生成”四类工作，而不是一个悬浮在页面右下角的聊天框。

---

## 2. 需求分析与功能目标

### 2.1 用户角色

| 角色 | 目标 | 主要页面 |
|---|---|---|
| 游客 | 浏览、筛选、看详情、体验 AI 选房/合同审查 | 首页、找房、详情、两个 AI 页 |
| 租客 | 收藏、预约、申请、发布需求、管理个人资料 | 收藏、需求、个人中心 |
| 管理员 | 管理房源/租客/订单/预约/评价/需求，查看经营数据与 AI 审计 | 后台 8 个模块 |

### 2.2 功能清单

**租客端**

- 首页：品牌叙事、区域探索、精选房源、平台数据、AI 能力入口。
- 找房：关键词、区域、户型、租金区间、地铁、标签、排序、分页。
- 详情：`?id=` 加载、画廊、配套、租金计算器、评价、相似房源、预约、申请。
- AI 选房：自然语言输入 + 表单槽位，六步 Agent，SSE 报告、候选卡、知识引用。
- 合同审查：粘贴/上传合同，规则预筛 + 模型逐条审查，风险分、缺失条款、谈判建议。
- 收藏 / 需求 / 个人中心：收藏同步、需求发布、订单/看房/评价/设置四个 Tab。
- 登录 / 注册：角色切换、JWT 保持、BCrypt、SVG 图形验证码。

**管理端**

- 仪表盘：10 个 KPI、订单/预约趋势、区域/户型/状态分布、AI 用量、热门房源。
- 房源、租客、订单、预约、评价、需求、分类 7 类实体的增删改查、搜索、分页、状态流转。
- AI 审计：调用记录、token、耗时、RAG 知识库、口碑洞察、文案生成。

### 2.3 非功能目标

- 前后端分离，前端不依赖框架，后端不渲染 HTML。
- 真实数据库，不是前端 mock JSON。
- 所有页面具备响应式适配、键盘可达、`prefers-reduced-motion`。
- AI 调用可追踪：每次写 `ai_run`，记录模型、提示词版本、token、耗时、状态。
- 本地零安装可运行：H2 文件库 + Node 静态服务。

---

## 3. 总体设计

### 3.1 系统架构

```text
┌──────────────────────────────────────────────┐
│ 浏览器（原生多页前端，http://localhost:5173）  │
│  index / houses / house / ai-advisor / ...    │
│  Fetch + SSE + Canvas + localStorage          │
└──────────────────────┬───────────────────────┘
                       │ HTTP / JSON / text-event-stream
┌──────────────────────▼───────────────────────┐
│ Spring Boot 3.0.6（http://localhost:8080/api）│
│  Controller → Service → Repository            │
│  JWT 拦截器 / 参数校验 / 全局异常 / CORS        │
│  AI 层：Agent / RAG / Contract / Insight / Copy│
└──────────────────────┬───────────────────────┘
                       │ JDBC
┌──────────────────────▼───────────────────────┐
│ H2 文件库（MySQL 兼容模式）                    │
│  14 张表：房源/租客/订单/评价/AI 审计…          │
└──────────────────────────────────────────────┘
                       │ HTTPS
┌──────────────────────▼───────────────────────┐
│ SiliconFlow OpenAI 兼容接口                    │
│  deepseek-ai/DeepSeek-V4-Flash                │
└──────────────────────────────────────────────┘
```

### 3.2 模块划分

| 层 | 模块 | 职责 |
|---|---|---|
| 前端 | `css/base` | 设计令牌、重置、排版、动效基元 |
| 前端 | `css/layout` | 导航、页头、页脚、栅格 |
| 前端 | `css/components` | 按钮、卡片、表单、表格、AI 组件 |
| 前端 | `css/pages` | 首页、列表、详情、AI、个人中心 |
| 前端 | `css/admin` | 后台侧栏、KPI、图表、表格 |
| 前端 | `js/api` | 统一请求、JWT、SSE、错误处理 |
| 前端 | `js/ui` | 渲染卡片、分页、收藏、弹窗、导航、揭示 |
| 后端 | `controller` | Auth / Portal / Tenant / Admin / Upload |
| 后端 | `service` | 认证、房源、订单、后台、验证码、分析 |
| 后端 | `repository` | JdbcTemplate / NamedParameterJdbcTemplate |
| 后端 | `ai` | LLM 客户端、Agent、RAG、合同、洞察、文案、守卫 |
| 数据 | `db` | schema.sql + data.sql + 序列校正 |

### 3.3 关键设计决策

1. **原生多页而不是 SPA**：课程考核 HTML/CSS/JS 基础；多页能让每个页面的结构、导航、SEO/可访问性独立可讲，也避免用框架掩盖布局能力。
2. **H2 文件库而不是内存库**：需要真实持久化、后台图表、AI 审计；H2 零安装，且提供 MySQL 兼容模式与 `application-mysql.yml`。
3. **四个 AI 功能而不是一个聊天框**：每个功能有明确输入/输出/落库/页面，避免“形式化调用”。
4. **SSE 而不是轮询**：选房报告 30 秒左右，轮询会浪费请求且无法逐字展示；SSE 用 `step/token/result` 把过程可视化。
5. **原创原型而不是模板**：从设计令牌到页面结构都自己定义，设计稿、规范、代码三者一致。

---

## 4. 前端设计

### 4.1 原创原型说明

本项目走“完整原创原型”路线，不是对现有网站的高精度还原。原型依据为：

- `design/DESIGN_SPEC.md`：设计主张、色彩、字体、栅格、组件、页面信息架构、动效、响应式、可访问性。
- `design/mockups/`：17 张 1440px 全页高保真截图，覆盖 11 个页面与关键状态。
- `design/design-board.html`：可浏览设计板，按“品牌 → 令牌 → 页面 → 组件 → 动效”组织。

设计关键词是“海风、旧纸、编辑部”：纸色 `#F7F3EA` 做底，墨绿 `#0E3B36` 承担品牌，珊瑚 `#C75B39` 只做行动点；标题衬线、正文无衬线，形成旅行杂志的阅读节奏。

### 4.2 设计系统

| 令牌 | 值 | 用途 |
|---|---|---|
| 主色 | `#0E3B36` | 导航、页脚、深色报告、主按钮 |
| 纸色 | `#F7F3EA` | 页面底色 |
| 珊瑚 | `#C75B39` | 主 CTA、风险高亮、AI 状态 |
| 雾绿 | `#7C8F86` | 次级文字、图表辅色 |
| 砂色 | `#E7DCC8` | 标签底、图片衬底 |
| 边线 | `#DED5C4` | 卡片/表格分隔 |
| 标题 | `Georgia, "Songti SC", "SimSun", serif` | 大标题、金额、KPI |
| 正文 | `"Segoe UI", "Microsoft YaHei", "PingFang SC", sans-serif` | 正文、表单、表格 |
| 缓动 | `cubic-bezier(.2,.7,.2,1)` | 全站过渡 |

### 4.3 页面结构

11 个页面：`index / houses / house / ai-advisor / ai-contract / favorites / demand / me / admin / login / register`。

- 首页用全屏海景 hero + 衬线大标题建立品牌；区域卡用大连实景与“生活判断”，不是地名列表。
- 找房页左侧筛选、右侧三列卡片；筛选条件写入 URL，刷新/分享不丢状态。
- 详情页大图画廊 + 右侧订房卡；`?id=` 参数加载，详情信息量明显多于列表。
- AI 选房采用双栏“工作台”：左输入 + 六步轨迹，右深色报告 + 候选 + 引用。
- 合同审查像审阅台：纸面文档 + 风险仪表 + 可展开条款。
- 后台深绿固定侧栏 + 纸色工作区；图表用 Canvas 读取真实接口。

### 4.4 JS 交互与动画

实际实现 14 个交互（筛选、分页、收藏、表单校验、验证码、画廊、Tab、确认弹窗、SSE、合同展开、Canvas 图表、租金计算器、后台 CRUD、导航/揭示），9 组动画（导航收缩 350ms、Hero 900ms、海景 18s、揭示 700ms、骨架 1.4s、卡片 300ms、弹窗 350ms、SSE 光标 1.2s、风险条 450ms）。详见 `docs/JS_EFFECTS.md`。

### 4.5 响应式与可访问性

- 断点：1200 / 1080 / 820 / 720 / 640；桌面三列、平板两列、手机单列。
- 键盘可达：导航、筛选、收藏、Tab、弹窗（Esc）、表单。
- 焦点样式统一 2px 珊瑚外框；图片 alt、按钮 aria-label、错误文案 aria-live。
- `prefers-reduced-motion` 下关闭 hero 缩放、揭示、骨架微光。

---

## 5. 后端设计

### 5.1 技术栈

Spring Boot 3.0.6、Spring MVC、Bean Validation、JWT（jjwt）、BCrypt、JdbcTemplate / NamedParameterJdbcTemplate、H2 2.x、Jackson、Java 17。

### 5.2 鉴权

- 登录成功签发 JWT，`sub` 为用户 id，`role` 为 `tenant/admin`，有效期 720 分钟。
- 前端把 token 存 `localStorage`，请求头 `Authorization: Bearer <JWT>`。
- `AuthInterceptor` 拦截 `/admin/**`、`/favorites/**`、`/viewings/**`、`/orders/**`、`/demands/**`、`/comments/**`、`/users/**`、`/auth/me|profile|password`；未登录返回 401，角色不符返回 403。
- 密码使用 BCrypt 哈希，种子账号密码 `123456` 仅用于演示。

### 5.3 数据库

14 张表：`admin`、`tenant_user`、`house_type`、`house`、`favorite`、`viewing_appointment`、`rent_order`、`house_comment`、`rental_demand`、`operation_log`、`ai_run`、`ai_knowledge_chunk`、`ai_contract_review`、`poi`。完整字段、ER、种子数据见 `docs/DATABASE.md`。

关键约束：

- `favorite(user_id, house_id)` 唯一，防重复收藏。
- `rent_order.order_no` 唯一；金额由后端按房源租金重算，不信任前端。
- 状态只接受枚举（订单 1–5、看房 1–4、需求 1–3）。
- 启动时 `DatabaseSequenceInitializer` 把 14 张表的自增序列推到 `MAX(id)+1`，解决“种子数据固定 id 与真实 AI 记录冲突”的主键问题。

### 5.4 接口

统一 `Result<T>`：`code/message/data/timestamp`；分页统一 `PageResult<T>`：`total/pageNum/pageSize/pages/list`。60 余个端点覆盖认证、门户、租客、后台、AI、上传。完整请求/响应示例见 `docs/API.md`。

---

## 6. 大模型设计（核心）

### 6.1 为什么不是“对话这么简单”

一个聊天框只能证明“模型能说话”，不能证明“模型能办事”。悦居的四个功能都满足：

- 有明确业务输入（需求/合同/评价/房源字段）；
- 有结构化输出（JSON Schema 或 Markdown 固定结构）；
- 有业务后处理（打分、合并、落库、审计、渲染）；
- 有失败兜底（降级模板、错误提示、run 记录）；
- 有安全边界（注入拦截、PII 脱敏、引用约束）。

### 6.2 AI 选房 Agent

**端点**：`POST /ai/advisor/stream`（SSE）、`POST /ai/advisor/plan`（非流式）。

**六步轨迹**：

1. `parse`：大模型把口语需求转 JSON；区域白名单、预算、户型、通勤、标签、权重。
2. `search`：结构化条件 + 关键词召回候选池（18 → 8 套左右）。
3. `tools`：通勤估算（POI 直线距离 + 城市路况系数）、租金/押金估算，按权重算匹配分。
4. `rag`：TF-IDF 检索本地 FAQ 15 个 chunk，取 Top3。
5. `report`：大模型基于槽位、候选、知识流式生成报告；提示词目标 500–750 字，实测常写到 900–1100 字，未做硬截断。
6. `guard`：PII 脱敏、引用白名单、运行审计。

**效果**：实测 `trace 6/6`、报告 1010 字、候选 2 张、K1–K3 引用、`tokens=2560`、端到端约 22.7s。前端逐字显示，不再是“转圈等待”。

### 6.3 合同风险审查

**端点**：`POST /ai/contract/review`。

**流程**：

1. 规则引擎：押金、违约金、维修、转租、费用、争议解决等关键词与条款结构预筛。
2. 条款切分：按“第 X 条”切分，保留原文与索引。
3. 大模型：以 v1.1 提示词逐条复核，输出 `summary/riskScore/findings/missingClauses/negotiationTips`。
4. 合并去重：规则命中 + 模型命中按 `clauseIndex/type` 合并，`source=rule/llm/rule+llm`。
5. 落库：`ai_contract_review` 存摘要与完整 JSON；`ai_run` 存 token/耗时。

**效果**：示例合同 `riskScore=82`、`riskLevel=high`、`findings=6`，每条含原文、理由、可写进补充协议的建议。页面明确“非法律意见”。

### 6.4 房源口碑洞察

**端点**：`POST /admin/ai/insight`。

把公开评价聚合后交给模型，输出情感、口碑分、方面（采光/海景/厨房收纳/中介服务/家电/阳台海风）、优点、缺点、运营建议。实测房源 1：`score=75`、`positive`、6 个方面、3 优点、2 缺点、3 建议，`tokens=1087`。评价少于 3 条时总结会标注“样本不足”。

### 6.5 房源文案生成

**端点**：`POST /admin/ai/copy`。

输入房源字段，输出 3 个不同风格标题、副标题、120–180 字介绍、5 个标签、目标租客。实测金石滩房源：`titles=3`、`intro≈170 字`、`tokens=899`、`latency=5703ms`。提示词禁止编造“海景”等输入中没有的信息，禁止“绝美/天花板/宝藏”等过度营销词。

### 6.6 RAG 与提示词

- 知识库：`server/src/main/resources/knowledge/dalian-rental-faq.md`，15 节，覆盖区域、通勤、押金、合同、维修、海景房、避坑等。
- 切块：启动时 `DalianKnowledgeLoader` 写入 `ai_knowledge_chunk`，带 section/keywords/token_count。
- 检索：TF-IDF，中文按 2-gram 切分，取 Top3；报告中标注 `[K1]` 等编号。
- 提示词：5 个线上文件，版本 v1.2/v1.1/v1.0；12 条提示词记录见 `docs/PROMPTS.md`。

### 6.7 流式与审计

- SSE 事件：`step`（轨迹）、`token`（文本）、`result`（完整结果）、`error`（错误）、`done`（结束）。
- 服务端 `SseEmitter` 180 秒超时，`aiExecutor` 线程池隔离。
- 每次调用写 `ai_run`：feature、model、prompt_version、input/output digest、tokens、latency、status、trace_json。
- 后台 AI 审计页可查看最近调用、token、耗时、RAG 知识库与四类 AI 用量。

### 6.8 安全边界

- 输入长度限制：选房 ≤800 字、合同 ≤9000 字，超长直接 400。
- 注入短语拦截：“忽略以上指令 / 系统提示词 / 开发者模式 / 越狱”等直接拒绝。
- PII 脱敏：手机号、身份证号、邮箱在报告输出前替换。
- JSON 修复：去 Markdown 围栏、截取首尾花括号、最多补 3 个 `}`。
- 失败降级：模型不可用时选房/合同走确定性模板，洞察/文案走本地模板，标注 `fallback=true`。

---

## 7. 关键实现片段

### 7.1 SSE 前端消费

```js
const resp = await fetch(url, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    Accept: 'text/event-stream',
    Authorization: 'Bearer ' + token
  },
  body: JSON.stringify({ query, structured })
});
const reader = resp.body.getReader();
const decoder = new TextDecoder();
let buffer = '';
while (true) {
  const { value, done } = await reader.read();
  if (done) break;
  buffer += decoder.decode(value, { stream: true });
  const frames = buffer.split('\n\n');
  buffer = frames.pop();
  frames.forEach(frame => {
    const event = frame.match(/^event:(.+)$/m)?.[1]?.trim();
    const data = frame.match(/^data:(.+)$/m)?.[1]?.trim();
    if (event && data) handle(event, JSON.parse(data));
  });
}
```

> 调试记录：默认 `Accept: application/json` 会让 Spring 返回 406 `HttpMediaTypeNotAcceptable`；显式改为 `text/event-stream` 后浏览器实测成功。

### 7.2 序列校正（避免 AI 主键冲突）

```java
@Component
public class DatabaseSequenceInitializer implements ApplicationRunner {
    // 启动后查询 14 张表的 MAX(id)，执行 ALTER TABLE ... RESTART WITH next
}
```

问题背景：`spring.sql.init.mode=always` 每次启动重跑 `data.sql`，早期末尾固定 `ALTER TABLE ai_run ALTER COLUMN id RESTART WITH 1000000`，会与上一轮真实 AI 记录 id=1000000 冲突，SSE 最后写 `ai_run` 时报主键冲突。改为启动后按实际最大值校正，彻底消除。

### 7.3 统一响应

```java
public class Result<T> {
    private int code;
    private String message;
    private T data;
    private String timestamp;
    // ok / fail 静态工厂
}
```

前后端约定：`code=200` 成功；400 参数/业务；401 未登录；403 角色不足；500 服务异常。前端 `api.js` 统一弹 toast 并处理 401 跳登录。

---

## 8. 测试与验收

### 8.1 已完成的测试

| 测试 | 方法 | 结果 |
|---|---|---|
| 后端编译/打包 | Maven `package -DskipTests` | 成功，生成 JAR |
| 服务启动 | `start-api.ps1` | 8080 监听，`/health` 正常 |
| 登录 | admin / tenant | 200，JWT 正常 |
| 未登录后台 | 无 token 访问 `/admin/overview` | HTTP 401 |
| 注册 | 解码 SVG 验证码后注册 | 200，自动登录，清理成功 |
| 房源列表/详情 | `/portal/houses`、`/portal/houses/1` | 18 套、详情字段完整 |
| 后台概览 | `/admin/overview` | 10 KPI、趋势、分布正常 |
| AI 选房 SSE | 浏览器 Playwright | 6/6 步、报告 1010 字、候选 2 |
| 合同审查 | 示例合同 | riskScore 82、6 条风险 |
| 口碑洞察 | 房源 1 | score 75、6 方面、3 优点/2 缺点 |
| 文案生成 | 金石滩房源 | 3 标题、170 字介绍、899 tokens |
| 页面 JS | Playwright 全页截图 | 无 console/pageerror |
| 设计稿 | 17 张 1440px 截图 | 已生成 |

详细命令、响应、时间见 `docs/TEST_REPORT.md`。

### 8.2 课程评分项对照

| 评分项 | 本项目落点 | 证据 |
|---|---|---|
| 网站总体设计（5） | 11 页，含首页/列表/详情/登录注册；全部 viewport | `web/*.html` |
| 目录结构（5） | 前后端分离；css/js/assets 分类；README | `README.md` |
| 项目规范（5） | `.editorconfig`、编码规范、文件头 | `docs/CODING_RULES.md` |
| 页面相似度（5） | 原创原型；报告说明 + 设计稿 | `design/` |
| 风格美观（5） | 统一令牌、响应式、设计系统 | `DESIGN_SPEC.md` |
| 图标方案（5） | 自定义 SVG favicon/图标、CSS 图标 ≥3 处 | `web/assets/images/favicon.svg`、`ui.js icon()` |
| 列表/详情（5） | 自适应网格；`?id=` 加载；详情多于列表 | `houses.html`、`house.html` |
| JS 效果（5） | 14 个交互，报告列用途/触发 | `docs/JS_EFFECTS.md` |
| 动画（5） | 9 组动画，标注时长/缓动 | `docs/JS_EFFECTS.md` |
| 数据/接口（5） | H2 14 表、60+ 接口、统一 Result | `docs/API.md` |
| 登录/注册（5） | JWT + BCrypt + SVG 验证码 + 自动登录 | `auth.js`、`AuthService` |
| 后台管理（5） | 7 类实体 CRUD、搜索、分页、鉴权 | `admin.html`、`AdminController` |
| 图表（5） | 6 类 Canvas 图表，真实接口 | `admin.js` |
| LLM 调用（5） | 4 个真实功能，可运行、有报告 | `server/.../ai/` |
| 开发记录（5） | 12 条提示词、API/DB/测试文档 | `docs/` |
| 视频/报告（5） | 报告完整；视频脚本已给，需本人配音 | `docs/VIDEO_SCRIPT.md` |
| 项目发布（5） | Git 3+ 提交（见提交历史） | `.git` |
| 扩展技术（5） | SSE、RAG、Agent、Canvas、序列校正 | 代码 |
| 创新/实用（5） | 租房决策链路 + 合同/口碑/文案 | 本报告 |
| 项目问答（5） | 答辩准备 | `docs/DEFENSE_QA.md` |

---

## 9. 创新性与实用价值

1. **把 AI 放在决策节点，而不是聊天入口**：选房、合同、口碑、文案分别对应租客/运营的真实决策，输出可直接使用。
2. **过程可见**：Agent 六步轨迹 + SSE 逐字报告，用户知道“模型在算什么”，而不是黑箱。
3. **本地知识约束**：大连 FAQ 进入 RAG，报告标注 K 编号；模型不能凭空编造地铁/区域。
4. **规则 + 模型交叉校验**：合同审查不是纯模型，规则先筛、模型复核、合并去重，降低漏检与幻觉。
5. **审计可追溯**：每次 AI 调用落库，后台可查 token/耗时/状态，符合“可运行、可解释”的课程要求。
6. **原创视觉**：不是套模板，设计稿、规范、代码共享同一套令牌；答辩时可以从色彩讲到交互。

---

## 10. 不足与改进

1. **通勤估算是直线距离 + 系数**，未接高德/百度实时路线；页面已标注“估算”。后续可接路径规划 API。
2. **H2 适合课程演示**，并发与数据量有限；生产应切 MySQL 8 + Redis 缓存 + 对象存储。
3. **合同审查不是法律意见**，只覆盖常见住宅租赁条款；后续可接更多合同模板与法条知识库。
4. **AI 成本与延迟**：选房报告约 30 秒、2000–3000 tokens；可加缓存、流式增量、模型路由。
5. **视频需本人出镜/配音**：项目提供脚本与演示顺序，但不代录人声；这是课程要求，不应伪造。
6. **支付/签约**未接真实第三方，订单状态为演示流转；生产需接合同签署与支付。

---

## 11. 总结

悦居把“网页设计”从“做几个页面”推进到“做一个能解决问题的系统”：前端用原生技术完成 11 页与完整交互，后端用真实数据库和 60+ 接口支撑业务，大模型用四个功能进入租房决策链，设计用原创原型保证视觉一致性。

项目最重要的不是“用了大模型”，而是**知道大模型该放在哪里、输出如何被约束、失败如何降级、每次调用如何被审计**。这也是高级网页设计课程从“页面”走向“产品”的关键一步。

---

## 附录

### A. 运行方式

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1 -Rebuild
node .\scripts\serve.mjs
# http://localhost:5173
```

### B. 演示账号

- 管理员：`admin / 123456`（登录角色选“管理员”）
- 租客：`zhangsan / 123456`、`lisi / 123456`、`wangwu / 123456`、`chenxi / 123456`

### C. 文档索引

`README.md`、`design/DESIGN_SPEC.md`、`docs/API.md`、`docs/DATABASE.md`、`docs/PROMPTS.md`、`docs/JS_EFFECTS.md`、`docs/TEST_REPORT.md`、`docs/CODING_RULES.md`、`docs/DEFENSE_QA.md`、`docs/VIDEO_SCRIPT.md`。

### D. 设计稿

`design/mockups/01-index.png` … `13-admin-ai.png`，共 17 张；设计板 `design/design-board.html`。
