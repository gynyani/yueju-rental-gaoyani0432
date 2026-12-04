# 悦居 · 接口文档（API）

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-25
> 后端：Spring Boot 2.6.13（Java 17）｜数据库：MySQL 8（默认，库 `yueju_rental`）｜缓存：Redis 7｜Base URL：`http://localhost:8080/api`
> 在线验证方式：`Invoke-RestMethod` / Postman / 浏览器 Fetch；所有示例均来自本地真实运行结果。

---

## 1. 通用约定

### 1.1 请求

- 编码：UTF-8；`Content-Type: application/json`（上传接口为 `multipart/form-data`）。
- 鉴权：除公开接口外，请求头带 `Authorization: Bearer <JWT>`。
- 时间：`LocalDate` 使用 `yyyy-MM-dd`；时间戳使用 `yyyy-MM-ddTHH:mm:ss`。
- 金额：整数，单位元；面积：小数，单位㎡；通勤：整数，单位分钟。
- CORS：允许 `http://localhost:5173` 等本地来源；生产可在 `WebConfig` 收紧。

### 1.2 统一响应

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": "2026-11-25 12:37:41"
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| `code` | int | 200 成功；400 参数/业务错误；401 未登录；403 角色不足；500 服务异常 |
| `message` | string | 可直接展示给用户的中文提示 |
| `data` | any | 业务数据；删除类接口返回 `"ok"` |
| `timestamp` | string | 服务端时间 |

### 1.3 分页响应

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "total": 18,
    "pageNum": 1,
    "pageSize": 3,
    "pages": 6,
    "list": []
  }
}
```

- `pageNum` 从 1 开始；`pageSize` 默认 10（门户列表默认 9）。
- 列表接口均返回 `PageResult`，后台表格直接使用 `total/pages` 渲染分页。

### 1.4 鉴权矩阵

| 路径 | 是否需要 JWT | 角色 |
|---|---|---|
| `/auth/captcha`、`/auth/login`、`/auth/register` | 否 | — |
| `/portal/**` | 否 | — |
| `/ai/info`、`/ai/advisor/**`、`/ai/contract/review` | 否（合同审查可匿名） | — |
| `/auth/me`、`/auth/profile`、`/auth/password` | 是 | tenant / admin |
| `/favorites/**`、`/viewings/**`、`/orders/**`、`/demands/**`、`/comments/**`、`/users/**` | 是 | tenant |
| `/admin/**`（含 `/admin/ai/**`） | 是 | admin |
| `/health` | 否 | — |

未带 token 访问 `/admin/overview` 返回 HTTP 401：

```json
{ "code": 401, "message": "请先登录", "data": null }
```

### 1.5 状态码字典

| 枚举 | 值 |
|---|---|
| 订单状态 | 1 待确认 / 2 已确认 / 3 已签约 / 4 已完成 / 5 已取消 |
| 看房状态 | 1 待确认 / 2 已确认 / 3 已完成 / 4 已取消 |
| 需求状态 | 1 待匹配 / 2 已匹配 / 3 已关闭 |
| 房源状态 | 1 上架 / 0 下架 |
| 评价显示 | 1 显示 / 0 隐藏 |
| 账号状态 | 1 正常 / 0 禁用 |

---

## 2. 端点总表

### 2.1 认证 `/auth`

| 方法 | 路径 | 说明 | 请求关键字段 |
|---|---|---|---|
| GET | `/auth/captcha` | 获取 SVG 图形验证码 | — |
| POST | `/auth/login` | 登录（租客/管理员） | `username, password, role` |
| POST | `/auth/register` | 注册并自动登录 | `username, password, nickname, phone, email, captchaId, captchaCode` |
| GET | `/auth/me` | 当前登录人资料 | Header |
| PUT | `/auth/profile` | 修改昵称/邮箱/手机/头像 | `nickname, email, phone, avatar` |
| PUT | `/auth/password` | 修改密码 | `oldPassword, newPassword` |
| POST | `/auth/logout` | 退出（前端清 token 即可） | — |

### 2.2 门户 `/portal`

| 方法 | 路径 | 说明 | 关键参数 |
|---|---|---|---|
| GET | `/portal/home` | 首页聚合（featured/districts/stats/types/communities/articles/marketTop） | — |
| GET | `/portal/houses` | 房源列表 | `keyword, district, communityId, roomCount, minRent, maxRent, metro, tag, orientation, decoration, elevator, typeId, sort, pageNum, pageSize` |
| GET | `/portal/houses/{id}` | 房源详情（含 `community/agent/nearby`，并累加浏览） | 路径 id |
| GET | `/portal/houses/{id}/comments` | 房源评价 | 路径 id |
| GET | `/portal/meta` | 分类、区域与筛选字典 | — |
| GET | `/portal/communities` | 小区分页 | `keyword, district, sort, pageNum, pageSize` |
| GET | `/portal/communities/{id}` | 小区详情（含在租房源与 12 月走势） | 路径 id |
| GET | `/portal/agents` | 经纪人分页 | `keyword, district, pageNum, pageSize` |
| GET | `/portal/agents/{id}` | 经纪人详情（含其维护房源） | 路径 id |
| GET | `/portal/articles` | 资讯分页 | `category, keyword, pageNum, pageSize` |
| GET | `/portal/article-categories` | 资讯分类及计数 | — |
| GET | `/portal/articles/{id}` | 文章详情（含相关文章，并累加阅读） | 路径 id |
| GET | `/portal/market` | 城市与 8 区行情、12 个月趋势 | — |
| GET | `/portal/compare` | 房源对比 | `ids=1,2,3`（最多 4 个） |

`sort` 支持：`newest/latest`、`rentAsc/price_asc`、`rentDesc/price_desc`、`areaDesc/area_desc`、`popular`；默认精选优先。

### 2.3 租客 `/users`、`/favorites`…

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/users/overview` | 收藏/订单/看房/需求四个统计 |
| GET | `/favorites` | 我的收藏 |
| POST | `/favorites` | 收藏房源，body `{houseId}` |
| DELETE | `/favorites/{houseId}` | 取消收藏 |
| POST | `/viewings` | 预约看房 |
| GET | `/viewings/my` | 我的看房 |
| POST | `/orders` | 申请租房 |
| GET | `/orders/my` | 我的订单 |
| PUT | `/orders/{id}/cancel` | 取消订单 |
| POST | `/demands` | 发布求租需求 |
| GET | `/demands/my` | 我的需求 |
| POST | `/comments` | 发表评价 |
| GET | `/comments/my` | 我的评价 |
| GET | `/users/summary` | 个人中心摘要（兼容旧前端） |

### 2.4 后台 `/admin`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/admin/overview` | 仪表盘：13 KPI、趋势、分布、AI 用量、热门房源、`marketTrend`、`districtMarket` |
| GET | `/admin/communities` | 小区分页；`keyword, district, status` |
| PUT | `/admin/communities/{id}/status` | 小区上下架，body `{status}` |
| GET | `/admin/agents` | 经纪人分页；`keyword, district, status` |
| PUT | `/admin/agents/{id}/status` | 经纪人停用/恢复，body `{status}` |
| GET | `/admin/articles` | 资讯分页；`keyword, category, status` |
| PUT | `/admin/articles/{id}/status` | 资讯发布/下架，body `{status}` |
| DELETE | `/admin/articles/{id}` | 删除资讯 |
| GET | `/admin/houses` | 房源分页；支持 `keyword, district, roomCount, minRent, maxRent, typeId, status, sort` |
| GET | `/admin/houses/{id}` | 后台房源详情 |
| POST | `/admin/houses` | 新增房源 |
| PUT | `/admin/houses/{id}` | 更新房源 |
| DELETE | `/admin/houses/{id}` | 删除房源 |
| PUT | `/admin/houses/status` | 上下架，body `{id, status}` |
| GET/POST/PUT/DELETE | `/admin/house-types`、`/admin/house-types/{id}` | 房源分类 CRUD；列表返回 `houseCount`，删除前校验分类下是否有房源 |
| GET | `/admin/users` | 租客分页；`keyword, status` |
| POST/PUT/DELETE | `/admin/users`、`/admin/users/{id}` | 租客 CRUD |
| PUT | `/admin/users/status` | 启用/禁用 |
| GET | `/admin/orders` | 订单分页；`keyword, status` |
| PUT | `/admin/orders/status` | 订单状态流转 |
| DELETE | `/admin/orders/{id}` | 删除订单 |
| GET | `/admin/viewings` | 预约分页 |
| PUT | `/admin/viewings/status` | 预约状态流转 |
| GET | `/admin/comments` | 评价分页；`keyword, isShow` |
| PUT | `/admin/comments/show` | 显示/隐藏评价 |
| DELETE | `/admin/comments/{id}` | 删除评价 |
| GET | `/admin/demands` | 需求分页 |
| PUT | `/admin/demands/status` | 需求状态 |
| DELETE | `/admin/demands/{id}` | 删除需求 |
| GET | `/admin/logs` | 操作日志分页 |
| GET | `/admin/ai-runs` | AI 运行记录 |
| GET | `/admin/ai-meta` | AI 模型、提示词版本、知识库统计 |
| POST | `/admin/upload` | 上传图片，返回 URL |

### 2.5 AI

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| GET | `/ai/info` | 模型就绪、提示词版本、知识 chunk 数 | 公开 |
| POST | `/ai/advisor/plan` | 选房 Agent 非流式完整结果 | 公开 |
| POST | `/ai/advisor/stream` | 选房 Agent SSE 流式 | 公开 |
| POST | `/ai/contract/review` | 合同风险审查 | 公开（可带 token 落用户 id） |
| POST | `/admin/ai/insight` | 房源口碑洞察 | admin |
| POST | `/admin/ai/copy` | 房源文案生成 | admin |

---

## 3. 请求 / 响应示例

### 3.1 获取图形验证码

```http
GET /api/auth/captcha
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "captchaId": "00d25f7a87eb487880c0713f7fcc9806",
    "image": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0i..."
  }
}
```

- 前端把 `image` 直接赋给 `<img src>`，`captchaId` 与用户输入一起提交。
- 验证码 5 分钟过期，一次性使用；刷新会生成新 id。

### 3.2 登录

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "username": "zhangsan",
  "password": "123456",
  "role": "tenant"
}
```

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIi...",
    "role": "tenant",
    "name": "张小满",
    "user": {
      "id": 1,
      "username": "zhangsan",
      "nickname": "张小满",
      "email": "zhang@yueju.cn",
      "phone": "13900000001",
      "avatar": "",
      "status": 1,
      "createTime": "2026-11-25T11:30:08.898384"
    }
  }
}
```

管理员登录 body 必须带 `"role": "admin"`，返回 `admin` 资料；租客默认 `tenant`。密码使用 BCrypt 校验，数据库中不存明文。

### 3.3 房源列表（筛选 + 排序 + 分页）

```http
GET /api/portal/houses?district=沙河口区&minRent=2000&maxRent=3500&sort=rentAsc&pageNum=1&pageSize=3
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "total": 5,
    "pageNum": 1,
    "pageSize": 3,
    "pages": 2,
    "list": [
      {
        "id": 4,
        "typeId": 3,
        "typeName": "公寓",
        "title": "星海广场·海景开间",
        "subtitle": "一室一厅，南向看海，可短租",
        "district": "沙河口区",
        "street": "星海广场",
        "layout": "1室1厅1卫",
        "roomCount": 1,
        "area": 32.0,
        "monthlyRent": 2100,
        "depositRule": "押一付三",
        "metroLine": "1号线",
        "metroStation": "星海广场站",
        "metroDistance": 280,
        "tags": "海景,独立卫浴,可短租,月付",
        "coverImg": "assets/images/house-12.jpg",
        "status": 1,
        "featured": 1
      }
    ]
  }
}
```

> 列表只返回卡片所需字段（完整的 `House` 结构也包含 intro/highlights/坐标等）；详情另取。

### 3.4 房源详情（URL 参数）

```http
GET /api/portal/houses/1
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "house": {
      "id": 1,
      "typeId": 1,
      "typeName": "整租",
      "title": "星海广场·海景两居",
      "subtitle": "落地窗看海，步行 8 分钟到星海广场",
      "district": "沙河口区",
      "street": "星海广场",
      "address": "大连市沙河口区星海街 42 号",
      "layout": "2室1厅1卫",
      "roomCount": 2,
      "hallCount": 1,
      "area": 78.0,
      "monthlyRent": 3200,
      "depositRule": "押一付三",
      "metroLine": "1号线",
      "metroStation": "星海广场站",
      "metroDistance": 500,
      "tags": "海景,近地铁,采光好,家电齐全",
      "coverImg": "assets/images/house-09.jpg",
      "gallery": "assets/images/house-09.jpg,assets/images/house-12.jpg,assets/images/house-01.jpg",
      "intro": "房子在星海广场东南侧，客厅整面落地窗正对海面……",
      "highlights": "270°海景视野,南北双阳台,全屋品牌家电",
      "status": 1
    },
    "comments": [
      {
        "id": 3,
        "userId": 3,
        "nickname": "王一舟",
        "content": "看房时中介很准时，房子和照片一致。厨房收纳偏少，两个人做饭会有点挤，其他都满意。",
        "score": 4,
        "isShow": 1,
        "createTime": "2026-11-22T12:10:00"
      }
    ],
    "avgScore": 4.0,
    "favorite": false,
    "similar": [
      { "id": 15, "title": "东港·商务公寓开间", "district": "中山区", "monthlyRent": 3300 }
    ],
    "prev": null,
    "next": { "id": 2, "title": "西安路·LOFT 复式一居" },
    "gallery": ["assets/images/house-09.jpg", "assets/images/house-12.jpg", "assets/images/house-01.jpg"]
  }
}
```

- `favorite` 在未登录时为 `false`；带 token 时会按当前用户判断。
- `prev/next` 用于详情页上下篇导航；`similar` 按区域或租金差 ≤600 召回。

### 3.5 申请租房

```http
POST /api/orders
Authorization: Bearer <JWT>
Content-Type: application/json
```

```json
{
  "houseId": 1,
  "startDate": "2026-12-01",
  "months": 3,
  "remark": "希望周末签约"
}
```

```json
{
  "code": 200,
  "message": "申请已提交",
  "data": {
    "id": 28,
    "orderNo": "YJ202611251238001",
    "userId": 1,
    "houseId": 1,
    "startDate": "2026-12-01",
    "months": 3,
    "monthlyRent": 3200,
    "depositAmount": 3200,
    "totalAmount": 12800,
    "status": 1,
    "createTime": "2026-11-25T12:38:00"
  }
}
```

- 后端按房源当前租金计算 `monthlyRent / depositAmount / totalAmount`，不信任前端金额。
- 订单号 `YJ + 日期 + 序号`，唯一索引。

### 3.6 后台仪表盘

```http
GET /api/admin/overview
Authorization: Bearer <admin JWT>
```

```json
{
  "code": 200,
  "data": {
    "kpi": {
      "houseTotal": 925,
      "houseOnline": 925,
      "userTotal": 50,
      "orderTotal": 77,
      "signedAmount": 419940,
      "pendingViewings": 47,
      "avgRent": 2516,
      "commentTotal": 74,
      "favoriteTotal": 55,
      "aiRuns": 15,
      "communityTotal": 190,
      "agentTotal": 120,
      "articleTotal": 85
    },
    "orderTrend": [
      { "date": "2026-11-27", "orders": 4, "viewings": 13 }
    ],
    "districtDistribution": [
      { "name": "沙河口区", "count": 8, "avgRent": 2468 }
    ],
    "layoutDistribution": [
      { "name": "一室一厅", "count": 45 }
    ],
    "statusDistribution": [
      { "name": "待确认", "value": 23 }
    ],
    "aiUsage": [
      { "name": "vision", "runs": 5, "tokens": 3822, "avgLatency": 6366 }
    ],
    "topHouses": [
      { "id": 1101, "title": "东港印象·南北通透 一室一厅 2,300 元/月", "monthly_rent": 2300, "coverImg": "assets/images/listings/listing-140.jpg", "district": "中山区", "favorites": 1 }
    ]
  }
}
```

> 仪表盘字段由 MySQL 聚合查询返回，列名已转成前端习惯的 `name/count/avgRent`；`aiUsage` 的 `name` 是模型别名（`vision/advisor/contract/insight/copy`）。`aiRuns`、`aiUsage` 会随真实调用递增，示例数值仅代表某次快照；`orderTrend` 只返回最近 7 天有数据的日期。

- `districtDistribution` / `layoutDistribution` / `aiUsage` / `topHouses` 均为小写驼峰/下划线混合字段，前端按示例键读取。
- `signedAmount` 为已签约/已完成订单总额；`avgRent` 为在售房源平均租金。

### 3.7 新增房源

```http
POST /api/admin/houses
Authorization: Bearer <admin JWT>
Content-Type: application/json
```

```json
{
  "typeId": 1,
  "title": "测试·西安路一居",
  "subtitle": "用于接口验收，稍后删除",
  "district": "沙河口区",
  "street": "西安路",
  "address": "大连市沙河口区西安路 100 号",
  "layout": "1室1厅1卫",
  "roomCount": 1,
  "hallCount": 1,
  "area": 45,
  "monthlyRent": 2300,
  "depositRule": "押一付三",
  "metroLine": "1号线",
  "metroStation": "西安路站",
  "metroDistance": 300,
  "tags": "近地铁,可做饭",
  "coverImg": "assets/images/house-01.jpg",
  "intro": "接口测试房源",
  "highlights": "近商圈",
  "status": 1,
  "featured": 0
}
```

```json
{
  "code": 200,
  "message": "房源已发布",
  "data": {
    "id": 19,
    "title": "测试·西安路一居",
    "monthlyRent": 2300,
    "status": 1,
    "createTime": "2026-11-25T12:40:00"
  }
}
```

- 新增后自增 id 从 19 开始；删除不会回退序列。
- 所有新增/修改/删除都会写 `operation_log`，后台可查。

### 3.8 AI 运行信息

```http
GET /api/ai/info
```

```json
{
  "code": 200,
  "data": {
    "model": "deepseek-ai/DeepSeek-V4-Flash",
    "ready": true,
    "mode": "live",
    "baseUrl": "https://api.siliconflow.cn/v1/chat/completions",
    "promptVersions": {
      "advisor-parse": "v1.2",
      "advisor-report": "v1.2",
      "contract-review": "v1.1",
      "insight": "v1.0",
      "copy": "v1.0"
    },
    "knowledgeChunks": 15,
    "features": ["advisor", "contract", "insight", "copy"]
  }
}
```

### 3.9 AI 选房 Agent（SSE）

```http
POST /api/ai/advisor/stream
Content-Type: application/json
Accept: text/event-stream
```

```json
{
  "query": "星海广场附近，一居，预算 2500，喜欢海景，能接受冬天风大",
  "structured": {
    "districts": ["沙河口区"],
    "budgetMin": 1500,
    "budgetMax": 3000,
    "commuteTarget": "大连软件园",
    "maxCommuteMinutes": 30
  }
}
```

服务端按顺序推送 5 种事件：

```text
event: step
data: {"key":"parse","title":"需求结构化","status":"running","detail":"解析区域、预算与通勤","ms":0,"data":null}

event: step
data: {"key":"parse","title":"需求结构化","status":"done","detail":"识别 沙河口区、预算 800-2500 元/月","ms":1286,"data":{...}}

event: token
data: {"t":"## 一句话结论\n"}

event: token
data: {"t":"星海广场海景开间，2100 元/月……"}

event: result
data: {"runId":1000020,"query":"...","slots":{...},"candidates":[...],"knowledge":[...],"report":"## 一句话结论...","steps":[...],"meta":{"model":"...","tokens":2560,"latencyMs":22728}}

event: done
data: {}
```

`result` 关键字段：

| 字段 | 说明 |
|---|---|
| `runId` | `ai_run` 主键，可在后台 AI 审计查到 |
| `slots` | 结构化需求：区域/预算/户型/通勤/标签/权重 |
| `candidates` | 候选房源，含 `score/reasons/tradeoff/commute` |
| `knowledge` | 命中的知识片段 `{id,section,excerpt}` |
| `report` | 完整 Markdown 报告（实测约 900–1100 字） |
| `steps` | 六步轨迹（key/title/status/detail/ms） |
| `meta` | 模型、token、耗时、是否降级 |

> 前端必须在请求头显式设置 `Accept: text/event-stream`。如果默认 `application/json`，Spring 会返回 `406 HttpMediaTypeNotAcceptable`，页面会显示“AI 服务暂时不可用”。

### 3.10 合同审查

```http
POST /api/ai/contract/review
Content-Type: application/json
```

```json
{
  "filename": "sample-contract.txt",
  "text": "房屋租赁合同（节选）\n第一条 租赁期限：自 2026 年 12 月 1 日起至 2027 年 11 月 30 日止。\n第二条 租金：每月人民币 2800 元，押金为两个月租金 5600 元。租赁期满后，押金在 30 个工作日内退还，若房屋有损坏可全部扣除。\n第三条 维修：房屋及附属设施的一切维修费用由乙方承担。\n第四条 提前退租：乙方提前退租的，押金不退，并需支付一个月租金作为违约金。\n第五条 转租：乙方不得转租，否则甲方有权立即收回房屋且不退押金。\n第六条 物业与取暖：物业费、取暖费均由乙方承担。\n第七条 争议解决：双方协商不成，由甲方所在地法院管辖。"
}
```

```json
{
  "code": 200,
  "message": "审查完成",
  "data": {
    "riskScore": 82,
    "riskLevel": "high",
    "summary": "该合同存在押金不退、维修责任转嫁、提前退租违约金过高等多项风险，建议签约前补充书面条款。",
    "findings": [
      {
        "clauseIndex": 2,
        "level": "high",
        "type": "押金退还",
        "title": "押金退还条件模糊",
        "quote": "租赁期满后，押金在 30 个工作日内退还，若房屋有损坏可全部扣除。",
        "reason": "退还时限过长，且“房屋有损坏”未区分自然损耗与人为损坏，房东可随意扣减。",
        "suggestion": "改为：退租验收后 7 个工作日内退还押金；仅对人为损坏按实际票据扣减，并附维修明细。",
        "source": "rule+llm"
      }
    ],
    "missingClauses": ["房东身份与产权证明", "租金涨幅与续租条件", "维修响应时限"],
    "negotiationTips": ["把押金退还时限压到 7 个工作日", "维修责任按主体结构/自然损耗/人为损坏拆分"],
    "knowledge": [{ "id": "K2", "section": "押金与违约金" }],
    "clauses": ["..."],
    "meta": { "model": "deepseek-ai/DeepSeek-V4-Flash", "promptVersion": "v1.1", "tokens": 2609, "latencyMs": 22903, "fallback": false },
    "reviewId": 2
  }
}
```

- 规则引擎先做关键词与条款结构预筛，再把规则命中与合同文本交给模型逐条复核，最后合并去重。
- `riskLevel`：`low / medium / high`；`findings[].level` 同一枚举。
- 合同正文不写入前端历史；仅审查结果与摘要落 `ai_contract_review`。

### 3.11 房源口碑洞察

```http
POST /api/admin/ai/insight
Authorization: Bearer <admin JWT>
Content-Type: application/json
```

```json
{ "houseId": 1 }
```

`houseId` 省略时分析全部公开评价。响应：

```json
{
  "code": 200,
  "message": "洞察已生成",
  "data": {
    "overallSentiment": "positive",
    "score": 75,
    "summary": "3 条评价整体满意，房源真实、海景采光佳，但厨房收纳不足、冬季海风大。",
    "aspects": [
      { "name": "采光", "sentiment": "positive", "count": 1, "evidence": "采光比照片还好，下午四点的光落在客厅地板上" },
      { "name": "厨房收纳", "sentiment": "negative", "count": 1, "evidence": "厨房收纳偏少，两个人做饭会有点挤" }
    ],
    "pros": ["房源与照片一致，可信度高", "采光好，海景视野佳", "家电全新，拎包入住省心"],
    "cons": ["厨房收纳空间不足，双人做饭局促", "冬季海风大，阳台实用性降低"],
    "suggestions": ["增加厨房收纳设施", "阳台加装防风帘或玻璃隔断"],
    "commentCount": 3,
    "avgScore": 4,
    "meta": { "model": "deepseek-ai/DeepSeek-V4-Flash", "promptVersion": "v1.0", "fallback": false, "latencyMs": 12019, "tokens": 1087 },
    "runId": 1000011
  }
}
```

### 3.12 房源文案生成

```http
POST /api/admin/ai/copy
Authorization: Bearer <admin JWT>
Content-Type: application/json
```

```json
{
  "title": "金石滩·滨海露台两居",
  "district": "金州区",
  "layout": "2室1厅1卫",
  "area": 88,
  "monthlyRent": 2400,
  "tags": "海景,露台,安静,可短租",
  "highlights": "独立露台,看海日落,可短租",
  "metroLine": "3号线",
  "metroStation": "金石滩站",
  "metroDistance": 1200
}
```

```json
{
  "code": 200,
  "message": "文案已生成",
  "data": {
    "titles": [
      "金石滩两居带露台，每天落日免费看",
      "2400住88平海景两居，露台看日落",
      "地铁3号线旁两居，短租也能看海"
    ],
    "subtitle": "推门见海、露台喝茶，下班回家像度假",
    "intro": "如果你受够了市中心电梯房的局促，金石滩这套 88㎡ 两居或许能让你换个活法……",
    "tags": ["海景日落", "独立露台", "88平两居", "可短租", "地铁沿线"],
    "audience": "预算有限、但想要居住品质和海景视野，对通勤时间接受度高的年轻人。",
    "meta": { "model": "deepseek-ai/DeepSeek-V4-Flash", "promptVersion": "v1.0", "tokens": 899, "latencyMs": 5703, "fallback": false },
    "runId": 1000012
  }
}
```

> 只传 `{houseId}` 会返回 400：“请先填写标题、区域和户型”。后台页从当前选中房源取字段后再调用。

### 3.13 房源分类 CRUD（后台）

```http
GET /api/admin/house-types
Authorization: Bearer <admin JWT>
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    { "id": 1, "typeName": "整租", "remark": "独立成套住宅，适合长期稳定居住", "houseCount": 8 },
    { "id": 2, "typeName": "合租", "remark": "共享公共区域，性价比优先", "houseCount": 1 }
  ],
  "timestamp": "2026-11-25 13:23:55"
}
```

```http
POST /api/admin/house-types
Content-Type: application/json

{ "typeName": "服务式公寓", "remark": "统一运营、带前台服务" }
```

```json
{
  "code": 200,
  "message": "分类已新增",
  "data": { "id": 6, "typeName": "服务式公寓", "remark": "统一运营、带前台服务", "houseCount": null },
  "timestamp": "2026-11-25 13:23:39"
}
```

更新用 `PUT /api/admin/house-types/{id}`（body 同上），删除用 `DELETE /api/admin/house-types/{id}`；删除前会执行 `SELECT COUNT(1) FROM house WHERE type_id = ?`，分类下仍有房源时返回业务错误，前端分类管理弹窗会提示。

### 3.14 小区 / 经纪人 / 资讯 / 行情 / 对比

小区列表支持区域、关键词与排序，返回字段包含 `houseCount/rentAvg` 聚合：

```http
GET /api/portal/communities?district=中山区&sort=priceDesc&pageNum=1&pageSize=12
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "total": 8,
    "pageNum": 1,
    "pageSize": 12,
    "list": [
      {
        "id": 5,
        "name": "桃源里",
        "district": "中山区",
        "area": "桃源",
        "buildYear": 2018,
        "buildingCount": 10,
        "householdCount": 980,
        "propertyFee": 4.0,
        "avgUnitPrice": 15310,
        "rentAvg": 3600,
        "metroLine": "5号线",
        "metroStation": "桃源站",
        "metroDistance": 500,
        "houseCount": 2
      }
    ]
  }
}
```

小区详情额外返回 `houses` 与 `trend`（12 条月度租金）：

```http
GET /api/portal/communities/1
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "community": { "id": 1, "name": "东港印象", "avgUnitPrice": 14490, "rentAvg": 2650, "propertyFee": 2.4, "houseCount": 2 },
    "houses": [{ "id": 1, "title": "星海广场·海景两居", "monthlyRent": 3200 }],
    "trend": [{ "month": "2025-12", "rent": 3021 }, { "month": "2026-11", "rent": 3200 }]
  }
}
```

经纪人列表与详情：

```http
GET /api/portal/agents?district=高新园区&pageNum=1&pageSize=12
GET /api/portal/agents/30
```

资讯列表与详情；详情会把 `views + 1`：

```http
GET /api/portal/articles?category=租房指南&keyword=合同&pageNum=1&pageSize=10
GET /api/portal/articles/50
```

行情返回 `city / months / districts / communities / agents`，其中 `months` 为 12 条城市月度点，`districts` 为 8 个区域的均价、租金、挂牌量与 12 月变化：

```http
GET /api/portal/market
```

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "city": { "avgPrice": 11031, "rentAvg": 2408, "month": "2026-11", "onlineHouses": 60, "communities": 50 },
    "months": [{ "month": "2025-12", "price": 10995, "rent": 2423, "listing": 3620 }],
    "districts": [{ "name": "高新园区", "avgPrice": 14674, "rentAvg": 2844, "listing": 525, "rentChange": -3 }],
    "communities": [{ "id": 5, "name": "桃源里", "avgUnitPrice": 15310 }]
  }
}
```

对比接口最多接受 4 个 id，返回顺序与请求一致；前端 `compare.html?ids=1,2,3` 与卡片“对比”按钮共用本地 `yj_compare_v1`：

```http
GET /api/portal/compare?ids=1,2,3
```

后台小区 / 经纪人 / 内容管理：

```http
GET /api/admin/communities?keyword=中山&status=1&pageNum=1&pageSize=10
PUT /api/admin/communities/1/status   { "status": 0 }
GET /api/admin/agents?district=中山区&pageNum=1&pageSize=10
PUT /api/admin/agents/3/status        { "status": 0 }
GET /api/admin/articles?category=租房指南&status=1&pageNum=1&pageSize=10
PUT /api/admin/articles/50/status     { "status": 0 }
DELETE /api/admin/articles/50
```

操作均写 `operation_log`，并校验管理员 JWT。

---

## 4. SSE 协议细节

### 4.1 事件类型

| event | data | 时机 |
|---|---|---|
| `step` | `{key,title,status,detail,ms,data}` | 每步开始/结束；`status = running/done/error` |
| `token` | `{t}` | 大模型每生成一段文本 |
| `result` | 完整结果对象 | 报告、候选、知识全部就绪后 |
| `error` | `{message}` | 输入非法、模型失败、超时 |
| `done` | `{}` | 正常结束；前端据此移除光标 |

### 4.2 六步 key

`parse` → `search` → `tools` → `rag` → `report` → `guard`。

### 4.3 前端消费

```js
const resp = await fetch(url, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream', Authorization: 'Bearer ' + token },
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

### 4.4 超时与降级

- 服务端 `SseEmitter` 超时 180 秒，单次模型请求超时 75 秒；线程池 `aiExecutor` 隔离，不阻塞 MVC 线程。
- 大模型不可用或 JSON 解析失败时：
  - 选房：生成确定性报告，`meta.fallback = true`，前端仍可演示；
  - 合同：规则结果兜底；
  - 洞察/文案：本地模板兜底并标注 `fallback`。
- 任何失败都会写 `ai_run.status = error`，后台可审计。

---

## 5. 错误示例

### 400 参数校验

```json
{
  "code": 400,
  "message": "请输入 11 位手机号",
  "data": null
}
```

### 400 业务错误

```json
{ "code": 400, "message": "该房源已下架，暂时不能申请", "data": null }
```

### 401 未登录

```json
{ "code": 401, "message": "登录已过期，请重新登录", "data": null }
```

### 403 角色不足

```json
{ "code": 403, "message": "没有权限访问该资源", "data": null }
```

### 500 服务异常

```json
{ "code": 500, "message": "服务开小差了，请稍后重试", "data": null }
```

`GlobalExceptionHandler` 统一捕获 `BusinessException`、`MethodArgumentNotValidException`、`HttpMessageNotReadableException` 与未知异常，不把堆栈返回前端。

---

## 6. 快速验证命令

```powershell
$base = 'http://localhost:8080/api'

# 登录
$login = Invoke-RestMethod -Method Post -Uri "$base/auth/login" `
  -ContentType 'application/json' `
  -Body '{"username":"admin","password":"123456","role":"admin"}'
$token = $login.data.token

# 门户列表
Invoke-RestMethod "$base/portal/houses?pageNum=1&pageSize=3&sort=rentAsc"

# 后台概览
Invoke-RestMethod "$base/admin/overview" -Headers @{ Authorization = "Bearer $token" }

# AI 信息
Invoke-RestMethod "$base/ai/info"

# 合同审查
Invoke-RestMethod -Method Post -Uri "$base/ai/contract/review" `
  -ContentType 'application/json' `
  -Body (@{ filename = 'demo.txt'; text = '……合同正文……' } | ConvertTo-Json)
```

> 生产环境请把 `123456` 换成强密码，并在网关层加 HTTPS、限流与审计；课程演示保持本地明文账号是为了降低验收成本。

---

## 7. 全国化与多模态新增接口（2026-11-27）

### 7.1 城市上下文

```http
GET /api/portal/cities
GET /api/portal/cities/{code}
GET /api/portal/cities/{code}/districts
GET /api/portal/home?city=dalian
GET /api/portal/meta?city=dalian
GET /api/portal/houses?city=dalian&page=1&size=9&district=沙河口区
```

- `code` 为城市拼音，例如 `dalian`、`beijing`、`chengdu`、`lhasa`。
- `portal/home` 返回 `featured`、`districts`、`stats`、`types`、`city`、`cities`、`articles`、`marketTop`、`market`，并带 `cache: HIT/MISS` 便于验证 Redis。
- Redis 键：`yueju:cache:cities:all`、`yueju:cache:home:<city>`、`yueju:cache:city:<city>`。

### 7.2 多模态看图估价

```http
POST /api/ai/vision/analyze
Content-Type: application/json

{
  "imageUrl": "assets/images/listings/listing-140.jpg",
  "question": "请说明房间类型、采光和可见家具，指出明显瑕疵",
  "city": "dalian"
}
```

`imageUrl` 支持：

- `assets/...` 本地图库相对路径；
- `http(s)://...` 公网图片；
- `data:image/...;base64,...` 前端上传图片。

响应关键字段：

- `analysis.roomType/style/condition/lighting/furniture/defects/suitableFor/suggestedRent/confidence/summary/tags`
- `model`、`requestedModel`、`fallbackModel`
- `status`：`success` 或 `fallback`
- `latencyMs`、`usage.promptTokens/completionTokens/totalTokens`
- `scope`：`网页与安卓 APP 共用 /ai/vision/analyze 接口`

主模型 `Qwen/Qwen3-Omni-30B-A3B-Instruct`，失败自动降级 `Qwen/Qwen3-VL-32B-Instruct`。接口 Key 只在服务端 `server/.env`，前端与 APK 不持有密钥。

### 7.3 2026-11-27 实测

```powershell
$body = @{ imageUrl='assets/images/listings/listing-140.jpg'; question='请说明房间类型、采光和可见家具，指出明显瑕疵'; city='dalian' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/ai/vision/analyze' -ContentType 'application/json' -Body $body
```

实测返回 `code=200`、`status=success`、`model=Qwen/Qwen3-Omni-30B-A3B-Instruct`、`promptTokens=578`、`completionTokens=218`、`totalTokens=796`、`latencyMs=13097`；识别为“客厅 / 采光良好”，可见家具为白色 L 型沙发、木质茶几、置物架，瑕疵为沙发靠垫褶皱与茶几使用痕迹。
