# 悦居 · 数据库文档（Database）

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-25
> 数据库：H2 2.x（MySQL 兼容模式）｜文件：`server/data/yueju.mv.db`
> 结构脚本：`server/src/main/resources/db/schema.sql`｜种子数据：`server/src/main/resources/db/data.sql`

---

## 1. 设计目标

1. **可重建**：删库后重启后端即可按 `schema.sql` + `data.sql` 重建，不依赖手工数据。
2. **可演示**：18 套房源覆盖大连 6 个区、4 种户型、多种租金与标签，足以演示筛选、详情、AI 选房。
3. **可审计**：AI 每次调用落 `ai_run`；合同审查额外落 `ai_contract_review`；后台操作落 `operation_log`。
4. **可迁移**：字段类型与 MySQL 8 兼容；提供 `application-mysql.yml`，改连接即可切换。

### 连接配置

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/yueju;MODE=MySQL;AUTO_SERVER=TRUE
    driver-class-name: org.h2.Driver
    username: sa
    password: ""
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql
      data-locations: classpath:db/data.sql
      encoding: UTF-8
```

> `AUTO_SERVER=TRUE` 允许同一台机器上的 H2 Console 连接正在运行的文件库；课程演示不需要额外安装数据库。

---

## 2. ER 关系

```text
admin (1) ─────< operation_log
tenant_user (1) ─┬─< favorite >─ house
                 ├─< viewing_appointment >─ house
                 ├─< rent_order >─ house
                 ├─< house_comment >─ house
                 ├─< rental_demand
                 └─< ai_contract_review

house_type (1) ──< house

ai_run                独立审计表（每次 LLM 调用一行）
ai_knowledge_chunk    独立 RAG 知识表（启动时从 FAQ 切块）
poi                   独立地标表（通勤估算）
```

- 业务表之间使用**逻辑外键**，没有建物理 `FOREIGN KEY`：课程演示需要频繁重置/删除测试数据，物理 FK 会增加顺序依赖；生产环境建议补 FK 与索引。
- `house` 的 `gallery` 是以逗号分隔的图片路径，前端拆成画廊；不是单独表，减少演示数据复杂度。
- `tags/highlights` 同样以逗号分隔，前端 `split(',')` 渲染为标签。

---

## 3. 表结构字典

### 3.1 `admin` 管理员

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 管理员 id |
| username | VARCHAR(50) | UNIQUE, NOT NULL | 登录名 `admin` |
| password | VARCHAR(100) | NOT NULL | BCrypt 哈希 |
| real_name | VARCHAR(50) |  | 真实姓名 |
| phone | VARCHAR(20) |  | 手机号 |
| create_time | TIMESTAMP | DEFAULT now | 创建时间 |

### 3.2 `tenant_user` 租客

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 租客 id |
| username | VARCHAR(50) | UNIQUE, NOT NULL | 登录名 |
| password | VARCHAR(100) | NOT NULL | BCrypt 哈希 |
| nickname | VARCHAR(50) |  | 昵称 |
| email | VARCHAR(100) |  | 邮箱 |
| phone | VARCHAR(20) |  | 手机号 |
| avatar | VARCHAR(255) |  | 头像 URL |
| status | TINYINT | DEFAULT 1 | 1 正常 / 0 禁用 |
| create_time | TIMESTAMP | DEFAULT now | 创建时间 |

### 3.3 `house_type` 房源分类

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 分类 id |
| type_name | VARCHAR(50) | UNIQUE, NOT NULL | 整租 / 合租 / 公寓 / 海景房 |
| remark | VARCHAR(200) |  | 说明 |

### 3.4 `house` 房源（核心表）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 房源 id |
| type_id | BIGINT | NOT NULL | 逻辑关联 `house_type.id` |
| title | VARCHAR(120) | NOT NULL | 标题 |
| subtitle | VARCHAR(180) |  | 副标题 |
| district | VARCHAR(40) | NOT NULL | 沙河口区/中山区/西岗区/甘井子区/高新园区/金州区 |
| street | VARCHAR(60) |  | 商圈/街道 |
| address | VARCHAR(200) |  | 详细地址 |
| layout | VARCHAR(30) |  | 2室1厅1卫 |
| room_count | INT | DEFAULT 1 | 居室数 |
| hall_count | INT | DEFAULT 1 | 厅数 |
| area | DECIMAL(8,1) | DEFAULT 0 | 面积㎡ |
| floor | INT |  | 楼层 |
| total_floor | INT |  | 总楼层 |
| orientation | VARCHAR(20) |  | 朝向 |
| decoration | VARCHAR(20) |  | 精装/豪装/简装 |
| monthly_rent | INT | NOT NULL | 月租元 |
| deposit_rule | VARCHAR(30) |  | 押一付三 |
| service_fee | INT | DEFAULT 0 | 服务费 |
| metro_line | VARCHAR(30) |  | 1号线/2号线/3号线 |
| metro_station | VARCHAR(50) |  | 地铁站 |
| metro_distance | INT | DEFAULT 0 | 步行距离（米） |
| tags | VARCHAR(255) |  | 逗号分隔标签 |
| cover_img | VARCHAR(255) |  | 封面 |
| gallery | VARCHAR(1000) |  | 逗号分隔画廊 |
| intro | TEXT |  | 房源介绍 |
| highlights | VARCHAR(500) |  | 逗号分隔亮点 |
| lat / lng | DECIMAL(10,6) |  | 坐标（通勤估算） |
| status | TINYINT | DEFAULT 1 | 1 上架 / 0 下架 |
| featured | TINYINT | DEFAULT 0 | 1 精选 |
| publish_time | DATE |  | 发布时间 |
| create_time / update_time | TIMESTAMP | DEFAULT now | 审计时间 |

### 3.5 `favorite` 收藏

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 收藏 id |
| user_id | BIGINT | NOT NULL | 租客 |
| house_id | BIGINT | NOT NULL | 房源 |
| create_time | TIMESTAMP | DEFAULT now | 收藏时间 |
|  |  | UNIQUE(user_id, house_id) | 防重复收藏 |

### 3.6 `viewing_appointment` 看房预约

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 预约 id |
| user_id | BIGINT |  | 租客（可空，允许游客留资） |
| house_id | BIGINT | NOT NULL | 房源 |
| name | VARCHAR(40) | NOT NULL | 称呼 |
| phone | VARCHAR(20) | NOT NULL | 手机号 |
| visit_date | DATE | NOT NULL | 看房日期 |
| time_slot | VARCHAR(20) |  | 时段 |
| status | TINYINT | DEFAULT 1 | 1 待确认 / 2 已确认 / 3 已完成 / 4 已取消 |
| remark | VARCHAR(500) |  | 备注 |
| create_time | TIMESTAMP | DEFAULT now | 创建时间 |

### 3.7 `rent_order` 租房订单

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 订单 id |
| order_no | VARCHAR(40) | UNIQUE, NOT NULL | `YJ20261125...` |
| user_id | BIGINT | NOT NULL | 租客 |
| house_id | BIGINT | NOT NULL | 房源 |
| start_date | DATE | NOT NULL | 起租日 |
| months | INT | DEFAULT 1 | 租期 1–24 |
| monthly_rent | INT | NOT NULL | 下单时租金快照 |
| deposit_amount | INT | DEFAULT 0 | 押金 |
| total_amount | INT | NOT NULL | 总额 |
| status | TINYINT | DEFAULT 1 | 1 待确认 / 2 已确认 / 3 已签约 / 4 已完成 / 5 已取消 |
| remark | VARCHAR(500) |  | 备注 |
| create_time / update_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.8 `house_comment` 评价

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 评价 id |
| user_id | BIGINT | NOT NULL | 租客 |
| house_id | BIGINT | NOT NULL | 房源 |
| content | VARCHAR(1000) | NOT NULL | 评价正文 |
| score | TINYINT | DEFAULT 5 | 1–5 分 |
| is_show | TINYINT | DEFAULT 1 | 1 显示 / 0 隐藏 |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.9 `rental_demand` 求租需求

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 需求 id |
| user_id | BIGINT |  | 租客 |
| demand_type | VARCHAR(20) |  | 整租/合租 |
| district | VARCHAR(40) |  | 意向区域 |
| layout | VARCHAR(30) |  | 户型 |
| budget_min / budget_max | INT |  | 预算区间 |
| move_in_date | DATE |  | 入住日期 |
| contact | VARCHAR(40) |  | 联系人 |
| phone | VARCHAR(20) |  | 手机号 |
| remark | VARCHAR(500) |  | 备注 |
| status | TINYINT | DEFAULT 1 | 1 待匹配 / 2 已匹配 / 3 已关闭 |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.10 `operation_log` 操作日志

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 日志 id |
| admin_id | BIGINT |  | 操作管理员 |
| module | VARCHAR(50) |  | house/user/order/ai… |
| action | VARCHAR(100) |  | 动作描述 |
| target_id | VARCHAR(50) |  | 目标 id |
| detail | VARCHAR(500) |  | 详情 |
| client_ip | VARCHAR(50) |  | 客户端 IP |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.11 `ai_run` AI 调用审计

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 运行 id；从 1000000 起由种子数据占用，启动序列校正 |
| feature | VARCHAR(40) | NOT NULL | advisor/contract/insight/copy |
| model | VARCHAR(80) |  | DeepSeek-V4-Flash |
| prompt_version | VARCHAR(20) |  | v1.2 / v1.1 / v1.0 |
| input_digest | VARCHAR(64) |  | 输入摘要 SHA-256 |
| output_digest | VARCHAR(64) |  | 输出摘要 |
| prompt_tokens / completion_tokens / total_tokens | INT | DEFAULT 0 | token 统计 |
| latency_ms | INT | DEFAULT 0 | 耗时 |
| status | VARCHAR(20) |  | success/error/fallback |
| trace_json | TEXT |  | 步骤、候选、引用等轨迹 |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.12 `ai_knowledge_chunk` RAG 知识块

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | chunk id |
| doc_title | VARCHAR(120) |  | 文档标题 |
| section | VARCHAR(120) |  | FAQ 小节标题 |
| content | TEXT |  | 知识正文 |
| keywords | VARCHAR(255) |  | 关键词（空格分隔） |
| token_count | INT | DEFAULT 0 | 估算 token |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.13 `ai_contract_review` 合同审查记录

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 审查 id |
| user_id | BIGINT |  | 提交租客，可空 |
| filename | VARCHAR(200) |  | 文件名 |
| risk_score | INT |  | 0–100 |
| finding_count | INT |  | 风险条数 |
| summary | VARCHAR(1000) |  | 总体结论 |
| result_json | TEXT |  | 完整审查 JSON |
| create_time | TIMESTAMP | DEFAULT now | 时间 |

### 3.14 `poi` 地标

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | POI id |
| name | VARCHAR(60) | NOT NULL | 大连软件园/星海广场… |
| type | VARCHAR(20) |  | 产业园/商圈/交通/高校/景区 |
| district | VARCHAR(40) |  | 所在区 |
| lat / lng | DECIMAL(10,6) |  | 坐标 |
| remark | VARCHAR(200) |  | 说明 |

---

## 4. 种子数据

由 `data.sql` 在每次启动时 `MERGE INTO ... KEY(id)` 幂等写入：

| 表 | 种子行数 | 说明 |
|---|---|---|
| admin | 1 | `admin / 123456` |
| tenant_user | 4 | `zhangsan/lisi/wangwu/chenxi`，密码均 `123456` |
| house_type | 4 | 整租 / 合租 / 公寓 / 海景房 |
| house | 18 | 覆盖 6 区、1–3 居、2100–6800 元/月 |
| favorite | 5 | 用于个人中心统计 |
| house_comment | 24 | 房源评价，评分 3–5 |
| viewing_appointment | 18 | 待确认/已确认/已完成/已取消 |
| rent_order | 27 | 待确认到已完成各状态 |
| rental_demand | 6 | 待匹配/已匹配/已关闭 |
| operation_log | 8 | 后台操作记录 |
| ai_run | 6 | 历史 AI 调用样例 |
| ai_contract_review | 1 | 合同审查样例 |
| poi | 18 | 大连地标，用于通勤估算 |
| ai_knowledge_chunk | 15 | 启动时由 `DalianKnowledgeLoader` 切块写入 |

> 运行过程中新增的 AI 记录 id 从 1000000+ 继续增长；当前种子 `ai_run` 已占用 1000000 段，所以 `DatabaseSequenceInitializer` 会在启动后把序列推到 `MAX(id)+1`。

### 密码哈希

所有种子账号使用统一 BCrypt 哈希：

```text
$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
```

对应明文 `123456`。生产环境必须替换。

---

## 5. 重建步骤

### 方式 A：删库重建（推荐）

```powershell
# 1. 停止 8080 上的 Java 进程
Get-NetTCPConnection -LocalPort 8080 -State Listen | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }

# 2. 删除 H2 文件库
Remove-Item 'E:\hight  page\大作业\server\data\yueju.mv.db' -Force

# 3. 重新启动
powershell -ExecutionPolicy Bypass -File 'E:\hight  page\大作业\scripts\start-api.ps1' -Rebuild
```

启动日志出现 `DatabaseSequenceInitializer` 校正 14 张表、`DalianKnowledgeLoader` 写入 15 个 chunk 即成功。

### 方式 B：只清业务数据

保留 H2 文件，执行：

```sql
DELETE FROM favorite;
DELETE FROM viewing_appointment;
DELETE FROM rent_order;
DELETE FROM house_comment;
DELETE FROM rental_demand;
DELETE FROM operation_log;
DELETE FROM ai_contract_review;
DELETE FROM ai_run;
DELETE FROM house;
-- 重新执行 data.sql 恢复种子
```

### 方式 C：切 MySQL 8

1. 建库 `yueju`（utf8mb4）。
2. 执行 `server/src/main/resources/db/schema.sql`。
3. 执行 `server/src/main/resources/db/data.sql`。
4. 使用 `--spring.profiles.active=mysql` 启动，或在 `application-mysql.yml` 填写连接。
5. 注意 H2 的 `MERGE INTO ... KEY(id)` 语法在 MySQL 需改为 `INSERT ... ON DUPLICATE KEY UPDATE`；`schema.sql` 的字段类型已兼容 MySQL。

---

## 6. 一致性约束

| 约束 | 实现 |
|---|---|
| 用户名唯一 | `admin.username` / `tenant_user.username` UNIQUE |
| 同一房源只能收藏一次 | `favorite (user_id, house_id)` UNIQUE |
| 订单号唯一 | `rent_order.order_no` UNIQUE |
| 金额不信任前端 | 后端按房源当前租金重算 `monthly_rent/deposit/total` |
| 状态只接受枚举 | Service 层校验 1–5 / 1–4 / 1–3 |
| 删除租客 | 先清理其收藏/预约/订单/评价/需求，再删账号；后台记录日志 |
| 序列不冲突 | 启动 `MAX(id)+1` 校正 14 张表，避免固定 `ALTER TABLE` 与真实数据冲突 |

---

## 7. 验证 SQL

```sql
SELECT COUNT(*) FROM house;                 -- 18
SELECT COUNT(*) FROM tenant_user;           -- 4
SELECT COUNT(*) FROM rent_order;            -- 27
SELECT COUNT(*) FROM house_comment;         -- 24
SELECT COUNT(*) FROM ai_knowledge_chunk;    -- 15
SELECT MAX(id) FROM ai_run;                 -- 运行后 1000012+
SELECT district, COUNT(*) FROM house GROUP BY district ORDER BY COUNT(*) DESC;
SELECT status, COUNT(*) FROM rent_order GROUP BY status;
```

---

> 数据库不是“给前端凑数”的 JSON 仓库：房源、订单、评价、AI 审计之间有一致的业务语义，后台的每个图表都能追到一条 SQL。
