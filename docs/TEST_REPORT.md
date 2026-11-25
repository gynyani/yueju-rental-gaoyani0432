# 悦居 · 测试与验收报告

> 课程：高级网页设计 I ｜ 姓名：高亚妮 ｜ 学号：24001010432 ｜ 日期：2026-11-25

## 1. 验收结论

本轮验收针对 `E:\hight  page\大作业` 的最终版本，覆盖构建、接口、浏览器页面、租客流程、后台流程、四类大模型功能、数据库启动与设计板。

| 验收项 | 方法 | 结果 |
|---|---|---|
| 后端构建 | Maven `package` | 通过，生成 `yueju-rental-server-3.0.0.jar`（25,324,637 B） |
| 接口冒烟 | 30 个真实 HTTP 请求 | 30/30 通过，无异常 5xx |
| 浏览器页面 | Edge + Playwright，13 个页面访问 | 0 个 JS 错误、0 个请求失败、0 个 5xx |
| 租客流程 | 登录 → 个人中心 → 收藏 → 求租 | 全部通过，Tab 的 `aria-selected` 正确切换 |
| 后台流程 | 7 个模块切换 + AI 洞察 + AI 文案 | 全部通过，无 JS 错误 |
| AI 选房 Agent | SSE 真实调用 DeepSeek-V4-Flash | 6/6 步、1010 字报告、2 张候选、`tokens=2560` |
| 合同风险审查 | 规则 + 模型交叉校验 | `riskScore=82`、6 条风险、`tokens=2609` |
| 房源口碑洞察 | 后台真实调用 | 成功，`tokens=4269`（全量 24 条评价） |
| 房源文案生成 | 后台真实调用 | 成功，`tokens=2606` |
| 数据库 | 启动序列校正 + 种子数据 | 14 张表可用，主键冲突未复现 |
| 设计交付 | 17 张 1440px 截图 + 设计板 | 全部 1440px；设计板 13 张精选图 0 破图、无横向溢出 |

**结论：功能、页面、设计稿与版本记录均达到可运行、可截图、可答辩状态。** 未完成项是本人出镜的 1–3 分钟演示视频；Git 已完成 6 次提交，工作区干净。

## 2. 测试环境

| 项 | 值 |
|---|---|
| 操作系统 | Windows 11 家庭版中文版 10.0.26200 |
| CPU / 内存 | AMD Ryzen 7 8845H / 16 GB |
| JDK | OpenJDK 17.0.6（IntelliJ IDEA 内置 JBR） |
| Maven | IntelliJ IDEA 2023.1 内置 Maven 3 |
| Node / npm | v22.23.2 / 10.9.8 |
| 浏览器 | Microsoft Edge（Playwright `chromium` 通道，headless） |
| 后端 | Spring Boot 3.0.0，端口 8080，context `/api`，H2 文件库 |
| 前端 | 原生 HTML/CSS/JS，静态服务端口 5173 |
| 测试时间 | 2026-11-25 12:48–13:03（UTC+8） |

## 3. 构建与启动

### 3.1 后端构建

```powershell
$env:JAVA_HOME = 'E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\jbr'
$env:Path = "$env:JAVA_HOME\bin;E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\plugins\maven\lib\maven3\bin;$env:Path"
& "E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\plugins\maven\lib\maven3\bin\mvn.cmd" `
  -f "E:\hight  page\大作业\server\pom.xml" -q -DskipTests package
```

结果：`BUILD SUCCESS`，JAR 时间 2026-11-25 12:48:10。

### 3.2 运行状态

| 服务 | 地址 | 状态 |
|---|---|---|
| 后端 API | `http://localhost:8080/api` | 启动成功，Tomcat 8080 |
| AI 状态 | `GET /api/ai/info` | `ready=true`、`model=deepseek-ai/DeepSeek-V4-Flash`、`knowledgeChunks=15` |
| 前端 | `http://localhost:5173` | 11 个页面全部 200 |

启动日志关键行：

```text
Started YuejuApplication in 7.872 seconds
Tomcat started on port(s): 8080 (http) with context path '/api'
DatabaseSequenceInitializer : 已校正 14 张表的自增序列...
```

## 4. 接口验收（30/30）

测试账号：`admin / 123456`、`zhangsan / 123456`。以下均为真实 HTTP 请求，不是 Mock。

### 4.1 门户与公开接口

| # | 用例 | 请求 | 期望 | 实际 |
|---|---|---|---|---|
| 1 | 门户首页 | `GET /portal/home` | 200 | 200 |
| 2 | 房源列表 | `GET /portal/houses?pageNum=1&pageSize=6` | 200 | 200 |
| 3 | 房源排序 | `GET /portal/houses?sort=rentAsc&pageSize=3` | 200，租金升序 | 200，1450 / 1800 / 1900 |
| 4 | 房源详情 | `GET /portal/houses/1` | 200 | 200 |
| 5 | 筛选元数据 | `GET /portal/meta` | 200 | 200 |
| 6 | AI 状态 | `GET /ai/info` | 200，`ready=true` | 200 |

排序用例同时验证了前后端参数别名修复：前端传 `rentAsc`，后端 `HouseRepository.orderBy()` 识别并映射为 `monthly_rent ASC`。

### 4.2 认证与权限

| # | 用例 | 请求 | 期望 | 实际 |
|---|---|---|---|---|
| 7 | 管理员登录 | `POST /auth/login` + `role=admin` | 200 + JWT | 200 |
| 8 | 租客登录 | `POST /auth/login` + `role=tenant` | 200 + JWT | 200 |
| 9 | 错误密码 | `POST /auth/login` + 错误密码 | 400 业务错误 | 400 |
| 10 | 重复注册 | `POST /auth/register` + 已存在用户名 | 400 | 400 |
| 11 | 无 token 访问订单 | `GET /orders/my` | 401 | 401 |
| 12 | 租客越权后台 | 租客 token 访问 `GET /admin/overview` | 403 | 403 |

说明：登录失败采用业务错误码 400，而不是 HTTP 401；未携带/无效 token 才是 401。前端统一读取 `message` 展示，不受影响。

### 4.3 租客接口

| # | 用例 | 请求 | 期望 | 实际 |
|---|---|---|---|---|
| 13 | 个人概览 | `GET /users/overview` | 200 | 200，收藏 2 / 订单 8 / 预约 5 / 需求 2 |
| 14 | 我的订单 | `GET /orders/my` | 200 | 200 |
| 15 | 我的预约 | `GET /viewings/my` | 200 | 200 |
| 16 | 我的评价 | `GET /comments/my` | 200 | 200 |
| 17 | 我的收藏 | `GET /favorites` | 200 | 200 |
| 18 | 我的需求 | `GET /demands/my` | 200 | 200 |

### 4.4 后台接口

| # | 用例 | 请求 | 期望 | 实际 |
|---|---|---|---|---|
| 19 | 后台概览 | `GET /admin/overview` | 200 + 10 KPI | 200 |
| 20 | 房源管理 | `GET /admin/houses` | 200 | 200 |
| 21 | 租客账号 | `GET /admin/users` | 200 | 200 |
| 22 | 订单管理 | `GET /admin/orders` | 200 | 200 |
| 23 | 看房预约 | `GET /admin/viewings` | 200 | 200 |
| 24 | 评价审核 | `GET /admin/comments` | 200 | 200 |
| 25 | 求租需求 | `GET /admin/demands` | 200 | 200 |
| 26 | 操作日志 | `GET /admin/logs` | 200 | 200 |
| 27 | AI 审计 | `GET /admin/ai-runs` | 200 | 200 |
| 28 | AI 元数据 | `GET /admin/ai-meta` | 200 | 200 |

后台概览实测：`houseTotal=18`、`houseOnline=18`、`userTotal=4`、`orderTotal=27`、`signedAmount=252860`、`pendingViewings=13`、`avgRent=3023`、`commentTotal=24`、`favoriteTotal=5`、`aiRuns=30`（随演示调用递增）。

### 4.5 校验与安全

| # | 用例 | 请求 | 期望 | 实际 |
|---|---|---|---|---|
| 29 | 文案缺字段校验 | `POST /admin/ai/copy` 只传 `{houseId}` | 400 + 明确提示 | 400，“请先填写标题、区域和户型” |
| 30 | SQL 注入尝试 | `GET /portal/houses?keyword=' OR 1=1--` | 200 且不泄漏数据 | 200，`total=0`，无 500 |

数据访问全部通过 `JdbcTemplate` / `NamedParameterJdbcTemplate` 参数化，未拼接用户输入 SQL；密码使用 BCrypt；验证码为服务端 SVG；JWT 拦截器统一处理 401，角色拦截返回 403。

## 5. 浏览器验收

使用 Edge + Playwright，1440×1000 视口，逐段滚动触发 `.reveal` 后检查。

| 页面/流程 | 访问 | 结果 |
|---|---|---|
| 首页 | `/index.html` | 200，无 JS 错误 |
| 找房列表 | `/houses.html` | 200，无 JS 错误 |
| 房源详情 | `/house.html?id=1` | 200，无 JS 错误 |
| AI 选房初始态 | `/ai-advisor.html` | 200，无 JS 错误 |
| 合同审查初始态 | `/ai-contract.html` | 200，无 JS 错误 |
| 收藏（游客） | `/favorites.html` | 200，无 JS 错误 |
| 求租（游客） | `/demand.html` | 200，无 JS 错误 |
| 登录 | `/login.html` | 200，无 JS 错误 |
| 注册 | `/register.html` | 200，无 JS 错误 |
| 个人中心（订单） | `/me.html` | 200，登录态正常 |
| 个人中心（看房） | Tab 切换 | `aria-selected=true`，内容切换 |
| 收藏（租客） | `/favorites.html` | 200 |
| 求租（租客） | `/demand.html` | 200 |
| 后台仪表盘 | `/admin.html` | 200，登录态正常 |
| 后台 7 模块 | 房源/订单/预约/评价/账号/需求/AI | 7/7 切换成功，`is-active` 正确 |
| 后台 AI 卡片 | 生成洞察 + 生成文案 | 均成功返回，无 JS 错误 |

汇总：

```text
SUMMARY total=14 pages=0 with-errors
[admin-ai] errors=none
[me-viewings] active=true
```

说明：`total=14` 含 13 次页面访问与 1 次后台 AI 卡片操作；`pages=0 with-errors` 表示 13 次访问全部没有控制台错误、页面异常或失败请求。

## 6. 大模型功能验收

四次功能均为真实调用 `deepseek-ai/DeepSeek-V4-Flash`，结果写入 `ai_run` 审计表；无 Mock、无固定文案。

| 功能 | 审计 ID | 模型 / 提示词 | tokens | 耗时 | 关键结果 |
|---|---|---|---|---|---|
| AI 选房 Agent | 1000020 | V4-Flash / advisor v1.2 | 2560 | 端到端 22.7s | 6/6 步、1010 字报告、2 张候选、K1–K3 引用 |
| 合同风险审查 | 1000015 | V4-Flash / contract v1.1 | 2609 | 22.9s | `riskScore=82`、`high`、6 条风险 |
| 房源口碑洞察 | 1000021 | V4-Flash / insight v1.0 | 4269 | 56.0s | 全量 24 条评价，情感/口碑分/方面/建议完整 |
| 房源文案生成 | 1000022 | V4-Flash / copy v1.0 | 2606 | 13.0s | 标题、副标题、介绍、标签、目标租客完整 |

### 6.1 AI 选房 Agent

- 输入示例：“星海广场附近，一居，预算 2500，喜欢海景，通勤软件园，冬天风大”。
- SSE 首屏：提交 1.8s 后状态为“Agent 执行中”，不是空白等待。
- 结束状态：“报告已生成”；`trace 6/6`。
- 报告 1010 字，候选 2 张：星海广场海景开间 2100 元/月（82 分）、西安路 LOFT 2580 元/月（65 分）。
- 结果含 `runId=1000020`、`tokens=2560`、`latencyMs=22728`、`fallback=false`。
- 页面截图：`design/mockups/04b-ai-advisor-result.png`。

提示词目标是 500–750 字，模型实际写到约 900–1100 字；系统没有硬截断，保留完整建议。该偏差已记录在 `docs/PROMPTS.md` 与 `docs/REPORT.md`，答辩时按“模型输出长度存在波动”说明。

### 6.2 合同风险审查

- 输入：7 条示例租赁合同（275 字）。
- 结果：`riskScore=82`、`riskLevel=high`、6 条风险：押金退还、维修责任、提前解约、转租限制、费用承担、争议解决。
- 每条风险含 `clauseIndex`、`quote`、`reason`、`suggestion`、`source`；另返回缺失条款与协商建议。
- 页面明确“非法律意见”；截图：`design/mockups/05b-ai-contract-result.png`。

### 6.3 房源口碑洞察

- 后台选择“全部公开评价”时聚合 24 条评价，输出情感、口碑分、方面、优点、缺点与运营建议。
- 单套房源模式此前实测：房源 1，`score=75`、`positive`、6 个方面、3 优点、2 缺点、3 建议，`tokens=1087`。
- 全量模式因输入更长，`tokens=4269`、56s；UI 仍成功返回，无超时错误。

### 6.4 房源文案生成

- 选择金石滩房源生成：3 个标题、副标题、约 170 字介绍、5 个标签、目标租客。
- 单套模式实测 `tokens=899`、5.7s；本轮全量/默认房源 `tokens=2606`、13.0s。
- 结果只作为运营参考，不自动写回房源表，避免模型内容直接覆盖人工文案。

## 7. 数据库与稳定性

| 项 | 结果 |
|---|---|
| 表数量 | 14 张：user、house、house_type、favorite、order、viewing、comment、demand、admin_log、ai_run、ai_contract_review、poi、knowledge_chunk 等 |
| 种子数据 | 18 套房源、4 位租客、27 笔订单、18 条预约、24 条评价、6 条需求、18 个 POI、15 条知识 |
| 自增序列 | 启动时 `DatabaseSequenceInitializer` 校正 14 张表 `MAX(id)+1` |
| 主键冲突 | 多轮 AI 调用后未复现 `PRIMARY KEY ON PUBLIC.AI_RUN(ID)` |
| 数据文件 | `server/data/` H2 文件库；`spring.sql.init.mode=always` 可重复启动 |
| 事务 | 下单、收藏、后台状态更新均使用事务/单语句原子更新 |

历史问题与修复已在 `docs/DATABASE.md` 记录：`GeneratedKeyHolder.getKey()` 多列报错改为 `JdbcKeyUtil.id()`；`data.sql` 末尾固定 `ALTER TABLE ... RESTART` 与真实 AI 记录冲突，改为启动后动态校正。

## 8. 设计稿验收

| 项 | 结果 |
|---|---|
| 截图数量 | 17 张 PNG |
| 截图宽度 | 17/17 为 1440px |
| 截图内容 | 11 个页面 + AI 完成态、个人中心看房 Tab、后台房源弹窗等关键状态 |
| 设计规范 | `design/DESIGN_SPEC.md`，含主张、色彩、字体、栅格、组件、信息架构、动效、响应式、可访问性 |
| 设计板 | `design/design-board.html`，5 个章节，精选 13 张，点击可打开原图 |
| 破图 | 0 |
| 横向溢出 | 无（bodyWidth=1440，viewport=1440） |
| 控制台错误 | 0 |
| 全页高度 | 11,071px（设计板自身） |

设计板验收输出：

```text
title=悦居 · 设计板 | 高亚妮 24001010432
sections=idea,pages,components,motion,delivery
images=13 broken=0
scrollHeight=11071 bodyWidth=1440 viewport=1440
horizontalOverflow=false
errors=none
```

设计板精选 13 张，完整 17 张归档在 `design/mockups/`；未上板的 4 张是 AI 输入态、个人中心订单态、后台房源弹窗，用于补充“同一页面的另一种状态”。

## 9. 未覆盖与已知边界

| 项 | 说明 |
|---|---|
| 支付 | 订单只到“签约/完成”状态，无真实支付渠道 |
| 地图 | 通勤时间由规则估算，未接入实时路况/地图 SDK |
| 并发 | 单机 H2，未做多节点压测；适合课程演示，不适合生产 |
| AI 稳定性 | 模型输出长度与风险分存在波动（合同 82–85、报告 900–1100 字） |
| 移动端 | 已做响应式断点，但设计稿与验收以 1440px 桌面为主 |
| 视频 | `docs/VIDEO_SCRIPT.md` 已写，需本人出镜/本人语音录制 1–3 分钟 |
| Git | 已初始化 `main` 分支并完成 6 次语义提交：server、web、docs/design、test、chore、docs；工作区干净，`.env` 未被跟踪 |
| 密钥 | `server/.env` 含真实 `SILICONFLOW_API_KEY`，已在 `.gitignore` 中排除，未写入文档 |

## 10. 复现方式

1. 启动后端：`powershell -ExecutionPolicy Bypass -File scripts\start-api.ps1`
2. 启动前端：`node scripts\serve.mjs`，访问 `http://localhost:5173`
3. 账号：管理员 `admin / 123456`；租客 `zhangsan / 123456`
4. 接口冒烟：`pwsh -NoProfile -File scripts\acceptance-api.ps1`，30 项自动检查
5. 浏览器验收：用 Edge/Playwright 打开 11 个页面，检查控制台、登录态、后台 7 模块与 AI 卡片
6. 设计板：直接打开 `design/design-board.html`，确认 13 张图无破图、可打开原图

## 11. 验收签字

| 角色 | 结论 | 日期 |
|---|---|---|
| 开发者自测 | 功能、接口、页面、设计稿通过 | 2026-11-25 |
| 课程答辩准备 | 可作为演示基线；Git 历史已补齐，补视频后提交 | 2026-11-25 |
