# 悦居 · 全国租房平台：本轮升级与验收说明

> 高亚妮｜24001010432｜人工智能学院｜2026-11-27
>
> 适用课程：《高级网页设计 I》三级项目、《Web 架构技术》大作业

本轮针对“房源图重复 / AI 味重 / 数字字体不统一 / 业务只能大连用 / 没有安卓端 / 大模型不够高阶”逐项做了改造。下面是可以直接打开、查询、截图核对的口径。

## 1. 交付物

| 交付物 | 位置 | 当前口径 |
|---|---|---|
| 网页前端 | `web/`，本地 `http://localhost:5173` | 原生 HTML5 + CSS3 + ES6，多页应用，22 个页面；无 Vue/React/jQuery/Bootstrap/CDN |
| 后端服务 | `server/`，`http://localhost:8080/api` | Spring Boot 2.6.13 + MyBatis-Plus 3.5.2 + MySQL 8 + Redis 7 + JWT |
| 安卓 APP | `yueju-android-24001010432.apk` | 包名 `com.yueju.app`，versionCode 2 / versionName 1.1.0，minSdk 24，targetSdk 34，22.1 MB |
| 安卓源码 | `android/` | WebView 容器复用同一套网页与同一个多模态接口；构建说明 `android/BUILD.md` |
| 房源图库 | `web/assets/images/listings/` | 封面池 218 张（`cover-*.jpg` 162 张 AI 生成 + 56 张端正旧图），190 张在用且全部唯一 |
| 城市封面 | `web/assets/images/cities-final/` | 36 城各 1 张，统一裁切 |
| 图片来源 | `web/assets/images/listings/credits.json`、`cities-final/credits.json` | 218 条封面来源（AI 生成图记录模型、提示词与种子）；Wikimedia Commons 与 16 张公开室内设计网页图逐条记录 |
| 接口文档 | `docs/API.md` | 认证、门户、后台、AI 接口 |
| 数据库文档 | `docs/DATABASE.md` | 表结构、索引、种子数据口径 |
| 提示词记录 | `docs/PROMPTS.md` | 大模型提示词与迭代记录，12 条以上 |
| 测试记录 | `docs/TEST_REPORT.md` | 接口、页面、数据一致性测试 |
| 演示脚本 | `docs/VIDEO_SCRIPT.md` | 建议按此顺序录制课程视频 |

## 2. 全国化数据口径

- 36 个省会/直辖市/计划单列市，覆盖东北、华北、华东、华南、华中、西南、西北。
- 148 个区县，全部来自 `server/src/main/resources/data/cities.json`。
- 925 套在租房源：大连 50 套，其余 35 城各 25 套；190 套有唯一封面。
- 190 个小区、120 位经纪人、85 篇资讯、1776 条行情、190 个 POI。
- 租客侧：50 位用户，订单/预约/评价/收藏各不少于 50 条（随演示交互继续增长）。
- 每套房的 `cover_img` 都不同，且没有空值。

```sql
SELECT COUNT(*) FROM city;                         -- 36
SELECT COUNT(*) FROM house;                        -- 925
SELECT COUNT(DISTINCT cover_img) FROM house;       -- 190
SELECT COUNT(*) FROM community;                    -- 190
SELECT COUNT(*) FROM agent;                        -- 120
SELECT COUNT(*) FROM article;                      -- 85
SELECT COUNT(*) FROM market_stat;                  -- 1776
SELECT COUNT(*) FROM poi;                          -- 190
SELECT city_code, COUNT(*) FROM house GROUP BY city_code ORDER BY COUNT(*) DESC;
-- dalian 50；其余 35 城各 25
```

数据由 `GlobalDataSeeder` 以 `seed_meta.global-v11` 一次性重建。大连加载 50 个小区与 50 位经纪人，房源能分布到 8 个区县，不再全部落在中山区；其他城市各加载 4 个小区、2 位经纪人。

## 3. 图片与“去 AI 味”

### 3.1 房源图

- 原 `rooms/` 候选图先做 contact sheet 逐张筛选，剔除外景、空房、历史建筑、厨房、卫生间等不适合做封面的图。
- 24 张可用现代室内图复制为 `listing-132.jpg` 至 `listing-155.jpg`，统一裁成 720×480。
- 另从公开室内设计网页下载 16 张，生成 `listing-156.jpg` 至 `listing-171.jpg`；来源页、作者与“仅课程演示，版权归原作者”写入 `credits.json`。
- 没有使用安居客房源图，也没有把同一张图重复分配给多套房。
- `server/src/main/resources/data/room-images.txt` 共 218 行、218 个唯一文件名；大连用 15 张，其余 35 城各 5 张（2026-12-03 更新）。

### 3.2 城市图

- 36 城各一张 `cities-final/<code>.jpg`，统一比例；城市页和首页优先读接口 `cover`，接口不可用时回退到同目录封面。
- 不再使用汽车特写、砂锅、盆栽、人物肖像等误图。

### 3.3 版式与文案

- 首页从“56px 大衬线 + 非对称编辑式首屏”改成常见租房门户结构：面包屑 + 城市标题 + 城市/关键词/区县/租金搜索 + 本城概况侧栏 + 快捷入口 + 三列房源 + 热门城市/租金参考/租房指南 + 全国城市图片墙 + AI 入口。
- 城市页标题改为“全国城市租房”，卡片固定为“套均月租 / 在租”两列指标，单位 `元/月`、`套` 与数字同行，`white-space:nowrap`，不再出现“2,401 元 / 套”换行。
- 所有 `.yj-kicker`、`.yj-eyebrow` 英文眉题已通过 CSS 隐藏；`house.html` 的“VIEWING NOTES”改为“看房速记”，AI Cross-check 改为“用 AI 对比这套房”。
- 详情页把预约表单与经纪人卡从首屏右侧移到正文侧栏，左栏不再因右栏过长而整块下沉；首屏保留图集、价格、关键参数和操作。
- 景点式文案改为功能标题：`发布租房需求`、`我的收藏`、`房源对比`、`合同风险检查`、`按预算和通勤找房`、`上传房间照片，先做一次看房预检`。
- 数字统一：`editorial.css` 定义 `--num-size: 20px` 与 `@font-face "Yueju Digits"`（SimSun / Songti SC / STSong）；`[data-stat]`、`.yj-price`、`.yj-city-card__stats b`、`.yj-city-detail__stats b`、`.yj-side-stat strong`、`.yj-home-hero__note b`、`.gao_metric b` 等关键统计数字统一 20px 宋体、`tabular-nums`。
- 城市卡与首页数字不再混用 12/14/18px 多套字号；详情页主价格作为页面主视觉单独保留大字号。

## 4. 前后端业务复杂度

门户侧已落地：

- 城市上下文：`?city=` / `?code=`、城市弹层、区县切换、localStorage 记忆。
- 房源：关键词、区县、户型、租金、地铁、朝向、装修、电梯、标签、排序、分页、收藏、对比。
- 城市：36 城总览、城市详情、区县租金条、在租小区、经纪人、本城资讯。
- 交易链路：预约看房、租房订单、合同审查、收藏、浏览记录。
- AI：选房 Agent、合同审查、口碑洞察、房源文案、多模态看图。

后台侧：

- 仪表盘 KPI、房源/小区/经纪人/文章/行情/订单/预约/评论管理。
- 管理员与租客两套 JWT 角色；Redis 缓存城市、首页、城市详情。
- 79 个路由覆盖 Auth / Portal / Catalog / Tenant / Admin / Upload / AI。

核心技术：

- Spring Boot 2.6、MyBatis-Plus、MySQL 8、Redis 7、H2 备用、JWT、SSE、Jackson。
- 20 张表：`city`、`community`、`agent`、`house`、`house_type`、`article`、`market_stat`、`poi`、`favorite`、`viewing_appointment`、`rent_order`、`house_comment`、`demand`、`admin`、`tenant_user`、`ai_run` 等。
- 详情页相似房源、上一套/下一套已按 `city_code` 过滤，并 join `city` 表补 `city_name`；不会出现大连房源推荐重庆房源。

## 5. 多模态大模型

- 主模型：`Qwen/Qwen3-Omni-30B-A3B-Instruct`；降级模型：`Qwen/Qwen3-VL-32B-Instruct`；文本模型：`deepseek-ai/DeepSeek-V4-Flash`。
- 统一接口：`POST /api/ai/vision/analyze`，请求体 `{ "imageUrl": "...", "question": "...", "city": "dalian" }`。
- 返回：房间类型、风格、状况、采光、家具、缺陷、适合人群、建议租金、置信度、摘要、标签、模型名、耗时、token 用量。
- 网页 `ai-vision.html` 和安卓 APP 加载同一套页面、同一个接口、同一个模型；APP 不另写识别逻辑。
- 本轮实测（`global-v11` 重建后）：`assets/images/listings/listing-140.jpg` 返回 `model=Qwen/Qwen3-Omni-30B-A3B-Instruct`、`status=success`、`promptTokens=578`、`completionTokens=218`、`totalTokens=796`、`latencyMs=13097`，识别为“客厅 / 采光良好”，并指出沙发靠垫褶皱与茶几使用痕迹。

## 6. 安卓 APP

- 包名 `com.yueju.app`；versionCode 2；versionName 1.1.0；minSdk 24；targetSdk 34；22.1 MB。
- 结构：原生 `MainActivity` + `WebView`，加载 `file:///android_asset/web/index.html?api=...&city=dalian`。
- 已开启 JavaScript、DOM Storage、文件选择器、混合内容、本地文件访问；支持在 APP 内选择相册图片调用多模态接口。
- 顶部原生栏提供“服务器”设置：模拟器 `http://10.0.2.2:8080/api`，真机 `http://<电脑局域网 IP>:8080/api`。
- 资源同步：`android/app/src/main/assets/web` 为 22.7 MB / 270 文件，包含当前 22 页、CSS/JS、155 张在用房源图、36 张城市图；不含候选图库 `rooms`、`rooms2` 与旧城市候选图。
- APK 使用 `aapt2 + javac + d8 + zipalign + apksigner` 手工构建；构建脚本 `scripts/build-apk.ps1`。
- 关键修复：`aapt2 link -A` 在 Windows 上会把资源写成反斜杠路径，导致 `file:///android_asset` 找不到文件；脚本改为链接后用 `ZipArchive` 写入 `assets/web/...` 正斜杠路径。已验证 APK 内 `assets/web/index.html`、`assets/web/js/catalog.js`、`listing-140.jpg` 存在。
- 签名验证：`apksigner verify --verbose` 显示 v2/v3 scheme `true`。
- 本机没有 adb / 模拟器，本轮未做真机安装截图；构建、签名与资源路径已验证。

## 7. 最低要求对照

| 要求 | 当前实现 | 核对位置 |
|---|---|---|
| 原生前端，不用框架 | 22 页 HTML/CSS/ES6，无 Vue/React/jQuery/Bootstrap/CDN | `web/` |
| 页面数量与完整度 | 首页、城市、城市详情、找房、详情、小区、经纪人、行情、资讯、AI、登录、个人中心、后台等 22 页 | `web/*.html` |
| 视觉设计 | 门户式布局、统一宋体数字、真实城市/房源图、响应式 | `design/`、`web/css/` |
| 交互 | 城市切换、筛选、收藏、对比、预约、SSE、多模态上传 | `web/js/` |
| Spring Boot 后端 | 79 路由、分层 Controller/Service/Repository、统一 Result/异常 | `server/src/main/java/` |
| MyBatis-Plus | 房源、城市、后台分页与条件查询 | `server/.../repository/` |
| MySQL | `yueju_rental`，36 城/925 套/190 唯一封面 | `application-mysql.yml` |
| Redis | 城市、首页、城市详情缓存，键前缀 `yueju:cache:` | `RedisCacheService` |
| 至少 5 张核心表 | 20 张业务表 | `docs/DATABASE.md` |
| 前后台匹配 | 后台房源/小区/订单 API 与前台字段一致 | `docs/API.md` |
| 大模型 | DeepSeek-V4-Flash + Qwen3-Omni 多模态 | `docs/PROMPTS.md` |
| 安卓 APP | 可安装 APK，复用网页与大模型 | `yueju-android-24001010432.apk` |

## 8. 演示步骤

1. 启动后端：

```powershell
cd 'E:\hight  page\大作业'
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1
```

2. 启动前端：

```powershell
node .\scripts\serve.mjs
```

3. 浏览器打开 `http://localhost:5173/index.html`，依次演示：
   - 切换城市（北京/成都/拉萨），看首页数据随城市变化；
   - 进入找房页，按区县、租金、地铁筛选；
   - 打开房源详情，看真实封面、周边配套、预约看房；
   - 打开 `ai-vision.html`，选一张样例图，调用 Qwen3-Omni；
   - 登录后台，查看房源、城市、订单、AI 运行记录。

4. 安装 APK，打开后点右上角“服务器”，填电脑局域网地址，重新加载；其余操作与网页一致。

## 9. 已知边界

- APK 为课程演示签名，未上架应用商店；真机访问本地后端需要同一局域网与明文 HTTP 权限。
- 大模型需要 `server/.env` 中的 `SILICONFLOW_API_KEY`；未配置时多模态接口会明确返回“未配置 API Key”，不会伪造结果。
- 36 城每城 3 套是课程演示样本，不代表真实市场全量挂牌；城市、区县、行情、资讯会随接口数据更新。
- 房源图为 Wikimedia Commons 公开授权图与 16 张公开室内设计网页图，已逐张记录作者与许可证/来源页；提交包内保留 `credits.json` 便于核查。

