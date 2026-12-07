# agents.md · 悦居项目协作说明

> 高亚妮｜24001010432｜2026-11-27

## 1. 项目边界

- 项目根：`E:\hight  page\大作业`（`hight` 与 `page` 之间两个空格）。
- 前端：`web/`，原生 HTML5 + CSS3 + ES6，多页应用；禁止 Vue/React/jQuery/Bootstrap/CDN。
- 后端：`server/`，Spring Boot 2.6 + MyBatis-Plus + MySQL 8 + Redis 7 + JWT。
- 安卓：`android/`，WebView 容器，复用同一套网页和 `/api/ai/vision/analyze`。
- 图片：房源 `web/assets/images/listings/`、城市 `web/assets/images/cities-final/`；来源和许可证见各目录 `credits.json`。
- 文档：`docs/`；设计：`design/`；脚本：`scripts/`。

## 2. 命名与数据约束

- 前端 CSS 类名统一 `gao_` 前缀，新组件用 `yj-` 语义前缀；变量与函数用英文语义命名。
- 数据库表沿用业务名（`city`、`house`、`community` 等），字段下划线命名；不随意改字段，先改 `docs/DATABASE.md` 与迁移脚本。
- 房源封面必须唯一：`COUNT(*) = COUNT(DISTINCT cover_img)`。
- 城市封面统一 `assets/images/cities-final/<code>.jpg`。
- 所有对外数字使用宋体数字字体类（`--num` / `[data-stat]` / `.yj-price`），统计数字同一字号层级。

## 3. 构建与运行

```powershell
# 后端（默认 MySQL；无 MySQL 时用 H2）
powershell -ExecutionPolicy Bypass -File .\scripts\start-api.ps1

# 前端
node .\scripts\serve.mjs

# 安卓 APK（手工工具链，详见 android/BUILD.md）
powershell -ExecutionPolicy Bypass -File .\scripts\build-apk.ps1
```

## 4. 大模型调用约束

- 文本模型 `deepseek-v4-flash`（七牛云 `https://api.qnaigc.com/v1/chat/completions`）。
- 多模态主模型 `deepseek-v4-flash-vision-exp`，降级 `deepseek-v4-flash`。
- API Key 只放 `server/.env`，不写入前端、文档、截图、提交包；`scripts/start-api.ps1` 启动时解析 `.env` 注入环境变量。
- 五个功能的提示词放在 `server/src/main/resources/prompts/`，带 `<!-- version -->` 头；改提示词必须升版本号，`ai_run.prompt_version` 会记录。
- 多模态结果必须落 `ai_run`，记录模型、token、耗时、状态与输入输出摘要。
- 网页与安卓共用 `/api/ai/vision/analyze`；禁止在 APP 内另写一套识别逻辑。

## 5. 验收口径

- 36 城、925 套、190 个唯一封面（其余 735 套无封面，显示“暂无封面图”占位）、148 个区县。
- 每城至少 25 套；大连 50 套（15 套有封面），其余 35 城各 25 套（各 5 套有封面）；配套图 14 张（厨房 4、卫生间 6、卧室 3、冰箱 1）；小区 190、经纪人 120、资讯 85、行情 1776、POI 190。
- 首页、找房、城市、城市详情、看图估价、房源详情能正常打开。
- 后端接口通过 `docs/API.md` 的验证命令；Redis 缓存可回源。
- APK 可安装、可打开首页、可切换服务器地址、可调用多模态接口；APK 内资源路径必须是正斜杠。
- 提交前运行 `docs/TEST_REPORT.md` 中的检查项，并更新截图与提交包。

## 6. 已知限制

- 演示数据为课程样本，不等同真实全量挂牌。
- APK 为课程签名，真机访问本地后端需同一局域网和 HTTP 明文权限。
- 房源图来自 Wikimedia Commons 与 16 张公开室内设计网页图，已保留作者与许可证/来源页，不声称为平台自有版权图；网络图仅用于课程演示。
- 房源坐标与周边 POI 为演示坐标，地图只作位置示意，距离按直线估算。

## 7. 提交物约定

- 提交物统一放 `docs/`，命名 `24001010432-高亚妮-<用途>.md`、`24001010432-高亚妮.sql`、`24001010432-高亚妮.json`，源码包放项目根目录 `24001010432-高亚妮.zip`。
- 报告截图一律来自真实运行的项目（浏览器 / 模拟器 / 数据库客户端），不使用手绘或生成图充当页面截图；改代码后必须重截对应实现图。
- 每次改完代码：`scripts/pack_submit.py` 重打源码包，`docs/gen_interface.py`、`docs/snapshot_db.py` 重生成接口与数据库文档，保持文档与代码同步。
