# 悦居 · 测试与验收报告

> 课程：高级网页设计 I / Web 架构技术 ｜ 姓名：高亚妮 ｜ 学号：24001010432 ｜ 日期：2026-11-27

## 1. 验收结论

本轮按最终 `global-v11` 数据与最新前端做了一次完整复测。结果：后端可构建、22 个前台页面可打开、925 套数据与 190 张唯一封面一致、后台 13 项 KPI 正常、Qwen3-Omni 多模态接口真实返回、合同审查与 AI 选房 Agent 真实调用成功、APK 构建并签名通过。

| 检查项 | 方法 | 结果 |
|---|---|---|
| 后端构建 | Maven `package` | 通过；`yueju-rental-server-3.0.0.jar` 40,381,557 B，18:46 |
| 运行状态 | 8080 端口 | PID 18572；`/api/health` 可访问 |
| 城市/房源规模 | MySQL 实查 | city 36、house 925、cover_img 非空唯一 190、community 190（190 个唯一封面）、agent 120、article 85、market_stat 1776、poi 190 |
| 大连分布 | MySQL 实查 | 大连 50 套、8 个区县；其余 35 城各 25 套 |
| 楼层数据 | MySQL 实查 | `floor > total_floor` 的记录数为 0 |
| 前台页面 | Playwright 1440×1000，逐个访问 22 页 | 22/22 返回 200，无 `pageerror`，无 4xx/5xx |
| 首页/城市/找房/详情/行情 | 桌面截图 | 门户式布局、数字宋体、行情 Canvas 均正常 |
| 后台 | 管理员登录后截图 | 13 个 KPI：925 房源、50 租客、订单 50+（复测后 77）、190 小区、120 经纪人、85 资讯、15 次 AI 调用 |
| Qwen3-Omni 看图 | `POST /ai/vision/analyze` | `success`；客厅、采光良好；沙发褶皱/茶几使用痕迹；796 tokens、13097 ms |
| 合同审查 | `POST /ai/contract/review` | `riskScore=85`、7 条风险、8 条缺失条款；2656 tokens、10431 ms |
| AI 选房 Agent | `POST /ai/advisor/stream` | 6 步完成、1570 字报告、4 套候选、3729 tokens、26552 ms |
| 安卓 APK | aapt2 + javac + d8 + apksigner | 包名 `com.yueju.app`、versionCode 2 / versionName 1.1.0、22.1 MB；v2/v3 签名通过；assets 路径为正斜杠 |
| 图片一致性 | `room-images.txt` + `credits.json` + API | 封面池 218 行、218 条 credits；API 返回 190 个唯一 `coverImg` |

**结论：网页、后端、数据库、安卓端与多模态接口均达到可运行、可截图、可答辩状态。** 唯一未完成的是本人出镜/配音的演示视频；本机没有 adb / 模拟器，APK 未做真机安装截图。

## 2. 测试环境

| 项 | 值 |
|---|---|
| 操作系统 | Windows 11 家庭版中文版 10.0.26200 |
| CPU / 内存 | AMD Ryzen 7 8845H / 16 GB |
| JDK | OpenJDK 17.0.6（IntelliJ IDEA 内置 JBR） |
| Maven | IntelliJ IDEA 2023.1 内置 Maven 3 |
| Node / npm | v22.23.2 / 10.9.8 |
| MySQL | 8.0，`yueju_rental`，`root/root` |
| Redis | 7.x，`127.0.0.1:6379` |
| 浏览器 | Google Chrome，Playwright Core 1440×1000 |
| 后端 | Spring Boot 2.6.13，8080，context `/api`，profile `mysql` |
| 前端 | 原生 HTML/CSS/JS，静态服务 5173 |
| 测试时间 | 2026-11-27 18:15–18:50（UTC+8） |

## 3. 构建与启动

```powershell
cd 'E:\hight  page\大作业'
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1
node .\scripts\serve.mjs
```

构建日志显示：

```text
[start-api] 已启动，等待端口 8080 ...
[start-api] OK  http://localhost:8080/api  (PID 18572)
```

`GlobalDataSeeder` 日志确认：

```text
36 城、925 套房源、唯一封面 190 张
```

## 4. 数据一致性

```sql
SELECT COUNT(*) FROM city;                         -- 36
SELECT COUNT(*) FROM house;                        -- 925
SELECT COUNT(DISTINCT cover_img) FROM house;       -- 190
SELECT COUNT(*) FROM community;                    -- 190
SELECT COUNT(*) FROM agent;                        -- 120
SELECT COUNT(*) FROM article;                      -- 85
SELECT COUNT(*) FROM market_stat;                  -- 1776
SELECT COUNT(*) FROM poi;                          -- 190
SELECT COUNT(*) FROM house WHERE floor > total_floor; -- 0
SELECT city_code, COUNT(*) FROM house GROUP BY city_code ORDER BY COUNT(*) DESC;
```

后台 `/api/admin/overview` 实测：

```text
houseTotal 925 / houseOnline 925 / userTotal 50 / orderTotal 77
signedAmount 419940 / pendingViewings 47 / avgRent 2516
commentTotal 74 / favoriteTotal 55 / aiRuns 15
communityTotal 190 / agentTotal 120 / articleTotal 85
```

> 订单/预约/评价/收藏会随演示交互增长；种子基线各不少于 50，上表为本次查询快照。

## 5. 页面检查

用 Playwright 逐个访问 22 个页面，记录 `pageerror` 与 4xx/5xx 响应：

| # | 页面 | 结果 |
|---|---|---|
| 1 | `index.html` | 200，无错误 |
| 2 | `cities.html` | 200，无错误 |
| 3 | `city.html?code=beijing` | 200，无错误 |
| 4 | `houses.html` | 200，无错误 |
| 5 | `house.html?id=1129` | 200，无错误 |
| 6 | `communities.html` | 200，无错误 |
| 7 | `community.html?id=1` | 200，无错误 |
| 8 | `agents.html` | 200，无错误 |
| 9 | `agent.html?id=1` | 200，无错误 |
| 10 | `articles.html` | 200，无错误 |
| 11 | `article.html?id=1` | 200，无错误 |
| 12 | `market.html` | 200，无错误，Canvas 正常 |
| 13 | `compare.html` | 200，无错误 |
| 14 | `ai-advisor.html` | 200，无错误 |
| 15 | `ai-contract.html` | 200，无错误 |
| 16 | `ai-vision.html` | 200，无错误 |
| 17 | `favorites.html` | 200，无错误 |
| 18 | `demand.html` | 200，无错误 |
| 19 | `me.html` | 未登录跳登录页，无错误 |
| 20 | `admin.html` | 未登录跳登录页，无错误 |
| 21 | `login.html` | 200，无错误 |
| 22 | `register.html` | 200，无错误 |

## 6. 大模型复测

### 6.1 Qwen3-Omni 多模态

```powershell
$body = @{
  imageUrl = 'assets/images/listings/listing-140.jpg'
  question = '请说明房间类型、采光和可见家具，指出明显瑕疵'
  city = 'dalian'
} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/ai/vision/analyze' `
  -ContentType 'application/json' -Body $body
```

结果：`code=200`、`status=success`、`model=Qwen/Qwen3-Omni-30B-A3B-Instruct`、`promptTokens=578`、`completionTokens=218`、`totalTokens=796`、`latencyMs=13097`。识别为客厅、采光良好；可见白色 L 型沙发、木质茶几、置物架；瑕疵为沙发靠垫褶皱与茶几使用痕迹。

### 6.2 合同审查

同一份 7 条租赁合同节选，返回：`riskScore=85`、`riskLevel=high`、7 条 `findings`、8 条 `missingClauses`、`reviewId=3`；模型 `deepseek-ai/DeepSeek-V4-Flash`，`tokens=2656`，`latencyMs=10431`，`fallback=false`。

### 6.3 AI 选房 Agent

请求：

```json
{ "query": "我想在大连高新园区租一套两居，预算 3000 以内，通勤到软件园 30 分钟以内，最好近地铁" }
```

SSE 返回 `runId=15`，6 个步骤全部 `done`：需求结构化 → 候选召回（155 套中召回 4 套）→ 通勤/租金工具 → RAG（3 个知识片段）→ 报告生成（1570 字）→ 安全守卫。`tokens=3729`、`latencyMs=26552`、`fallback=false`；候选房源 id 均在允许集合内。

## 7. APK 检查

```powershell
& 'C:\Users\12836\AppData\Local\Android\Sdk\build-tools\34.0.0\aapt2.exe' dump badging `
  'E:\hight  page\大作业\yueju-android-24001010432.apk' | Select-Object -First 5
& 'C:\Users\12836\AppData\Local\Android\Sdk\build-tools\34.0.0\apksigner.bat' verify --verbose `
  'E:\hight  page\大作业\yueju-android-24001010432.apk'
```

结果：

- `package: name='com.yueju.app' versionCode='2' versionName='1.1.0'`
- `sdkVersion:'24'`、`targetSdkVersion:'34'`
- `apksigner`：v2/v3 scheme `true`
- APK 内 `assets/web/index.html`、`assets/web/js/catalog.js`、`assets/web/assets/images/listings/listing-140.jpg` 均存在，路径使用 `/`
- APK 大小 23,212,062 B（约 22.1 MB）

## 8. 仍未完成

- 演示视频需要本人出镜或本人配音，仓库只提供 `docs/VIDEO_SCRIPT.md` 逐镜脚本。
- 本机没有 `adb` / Android 模拟器，未做 APK 安装与真机截图；构建、签名、Manifest 与 APK 内资源已验证。
- 地图仍为本地 POI + 直线距离估算，未接入高德/百度。
- 36 城每城 3 套为课程演示样本，不代表真实市场全量挂牌。

## 2026-12-03 增量复测（房源扩容、配套图、地图）

| 项目 | 方法 | 结果 |
| --- | --- | --- |
| 房源规模 | API 全量分页拉取 | 925 套；36 城每城 ≥ 25 套，大连 50 套 |
| 封面唯一 | API `coverImg` 去重 | 190 个非空封面全部唯一；735 套显示“暂无封面图”占位 |
| 封面端正 | `scripts/photo_tilt.py` 竖线检测 | 选入的封面竖线偏角 ≤ 1° |
| 详情图集 | 浏览器打开 house.html?id=1660 | 5 张图带分类标签；“配套实景”显示厨房、卫生间、卧室、冰箱；无破图 |
| 嵌入地图 | 同上 | 高德瓦片加载正常，房源与 POI 标注 2 个，可拖拽缩放 |
| 无封面房源 | house.html?id=1680 | 主图区显示占位，配套图与地图正常 |

未复测：APK 重新打包（`android/app/src/main/assets/web` 仍是旧资源，需按 `android/BUILD.md` 重新同步）；AI 接口（SiliconFlow key 已停用）。
