# 悦居 · 数据库文档（Database）

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-27
> 数据库：MySQL 8（默认，`yueju_rental`）｜备用：H2 1.4.200（`MODE=MySQL`）
> 结构脚本：`server/src/main/resources/db/schema.sql`｜基础种子：`data.sql`｜增量自举：`GlobalDataSeeder`

---

## 1. 设计目标

1. **可重建**：删库后重启后端即可按 `schema.sql` + `data.sql` 重建，再由 `GlobalDataSeeder` 幂等补齐到答辩规模，不依赖手工数据。
2. **可演示**：925 套房源、190 个小区、120 位经纪人、85 篇资讯、1776 条行情、190 个 POI，覆盖全国 36 城与大连 8 个区，足以演示列表、筛选、详情、对比、行情与 AI 选房。
3. **可审计**：AI 每次调用落 `ai_run`；合同审查额外落 `ai_contract_review`；后台操作落 `operation_log`。
4. **可迁移**：默认 MySQL 8；H2 仅作为零安装备用库，字段类型与 MySQL 兼容。

### 连接配置

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/yueju_rental?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: root
    password: root
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql
      data-locations: classpath:db/data.sql
      encoding: UTF-8
```

> 默认 profile 为 `mysql`。若本机没有 MySQL，可设置 `YUEJU_PROFILE=h2` 使用 H2 文件库；H2 只用于零安装演示，不作为最终交付口径。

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
community (1) ──< house
agent (1) ──< house

article                独立资讯表（分类 / 封面 / 阅读量）
market_stat            区域 × 月度行情表（36 城区县 × 12 月）
seed_meta              自举标记表（当前 `global-v11`，保留历史键）

ai_run                独立审计表（每次 LLM 调用一行）
ai_knowledge_chunk    独立 RAG 知识表（启动时从 FAQ 切块）
poi                   独立地标表（通勤估算）
```

- `house.community_id` 与 `house.agent_id` 是新增逻辑外键：旧库由 `LegacySchemaMigrator` 按列 `ALTER TABLE` 补齐，避免 `CREATE TABLE IF NOT EXISTS` 不给旧表加列。
- `GlobalDataSeeder` 以 `seed_meta` 的 `global-v11` 为幂等标记：首次启动重建全国数据，之后只读不写，避免答辩重启时重复插入。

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
| district | VARCHAR(40) | NOT NULL | 中山区/西岗区/沙河口区/甘井子区/高新园区/金州区/旅顺口区/开发区 |
| street | VARCHAR(60) |  | 商圈/街道 |
| community_id | BIGINT |  | 逻辑关联 `community.id` |
| agent_id | BIGINT |  | 逻辑关联 `agent.id` |
| address | VARCHAR(200) |  | 详细地址 |
| layout | VARCHAR(30) |  | 2室1厅1卫 |
| room_count | INT | DEFAULT 1 | 居室数 |
| hall_count | INT | DEFAULT 1 | 厅数 |
| area | DECIMAL(8,1) | DEFAULT 0 | 面积㎡ |
| floor | INT |  | 楼层 |
| total_floor | INT |  | 总楼层 |
| orientation | VARCHAR(20) |  | 朝向 |
| decoration | VARCHAR(20) |  | 精装/豪装/简装 |
| elevator | TINYINT | DEFAULT 0 | 1 有电梯 / 0 无电梯 |
| view_count | INT | DEFAULT 0 | 详情浏览热度 |
| available_date | DATE |  | 可入住日期 |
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

### 3.15 `community` 小区

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 小区 id |
| name | VARCHAR(60) | UNIQUE, NOT NULL | 小区名 |
| district | VARCHAR(40) | NOT NULL | 区域 |
| area | VARCHAR(60) |  | 板块（星海 / 东港 / 软件园…） |
| address | VARCHAR(200) |  | 地址 |
| build_year | INT |  | 建成年代 |
| building_count / household_count | INT |  | 楼栋 / 户数 |
| green_rate / parking_rate | DECIMAL(4,1) |  | 绿化率 / 车位率 |
| property_fee | DECIMAL(5,2) |  | 物业费 元/㎡·月 |
| developer / property_company | VARCHAR(100) |  | 开发商 / 物业公司 |
| avg_unit_price / rent_avg | INT |  | 二手均价 / 在租套均 |
| metro_line / metro_station / metro_distance | VARCHAR / INT |  | 地铁信息 |
| tags | VARCHAR(255) |  | 逗号分隔标签 |
| cover_img | VARCHAR(255) |  | 封面 |
| intro | TEXT |  | 小区介绍 |
| lat / lng | DECIMAL(10,6) |  | 坐标 |
| status | TINYINT | DEFAULT 1 | 1 展示 / 0 下架 |

### 3.16 `agent` 经纪人

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 经纪人 id |
| name | VARCHAR(40) | NOT NULL | 姓名 |
| phone | VARCHAR(20) |  | 联系电话 |
| agency | VARCHAR(80) |  | 门店 / 机构 |
| title | VARCHAR(40) |  | 职级 |
| district | VARCHAR(40) |  | 服务区域 |
| years / deals | INT |  | 从业年限 / 累计成交 |
| rating | DECIMAL(3,1) | DEFAULT 5.0 | 评分 |
| tags | VARCHAR(255) |  | 熟悉板块等标签 |
| intro | VARCHAR(500) |  | 简介 |
| status | TINYINT | DEFAULT 1 | 1 在岗 / 0 停用 |

### 3.17 `article` 资讯

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 文章 id |
| title | VARCHAR(150) | NOT NULL | 标题 |
| category | VARCHAR(30) | NOT NULL | 租房指南/区域测评/避坑手册/政策流程/通勤参考/市场行情 |
| cover_img / summary | VARCHAR |  | 封面 / 摘要 |
| content | TEXT |  | 正文，段落以空行分隔 |
| author | VARCHAR(40) |  | 作者 |
| views | INT | DEFAULT 0 | 阅读量，详情自增 |
| tags | VARCHAR(255) |  | 标签 |
| publish_time | DATE |  | 发布日期 |
| status | TINYINT | DEFAULT 1 | 1 发布 / 0 下架 |

### 3.18 `market_stat` 行情

`market_stat` 以 `(district, month)` 唯一约束保存 36 城各区县 × 12 个月的均价、租金与挂牌量：

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 记录 id |
| district | VARCHAR(40) | NOT NULL | 区域 |
| month | VARCHAR(7) | NOT NULL | `YYYY-MM` |
| avg_unit_price | INT |  | 二手均价 元/㎡ |
| rent_avg | INT |  | 套均租金 元/月 |
| listing_count | INT | DEFAULT 0 | 挂牌量 |

### 3.19 `city` 城市

`city` 是国内 36 个城市的门户索引，前端城市页、首页城市墙与所有 `city` 参数都读它：

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 城市 id |
| code | VARCHAR(20) | UNIQUE | 英文代码，如 `dalian`、`beijing` |
| name | VARCHAR(40) | NOT NULL | 中文名 |
| pinyin | VARCHAR(40) |  | 拼音，用于搜索 |
| province | VARCHAR(40) |  | 省/直辖市 |
| region | VARCHAR(20) |  | 东北/华北/华东等 |
| tier | VARCHAR(10) |  | 一线/新一线/二线 |
| lat / lng | DECIMAL(10,6) |  | 城市中心坐标 |
| districts | VARCHAR(500) |  | 逗号分隔的区县列表 |
| hot | TINYINT | DEFAULT 0 | 是否热门城市 |
| cover_img | VARCHAR(255) |  | 城市图，`assets/images/cities-final/{code}.jpg` |
| intro | VARCHAR(500) |  | 城市租房说明 |
| status | TINYINT | DEFAULT 1 | 1 上线 / 0 下线 |

`seed_meta(seed_key, applied_time)` 保留历史自举键，当前 `GlobalDataSeeder` 的业务键是 `global-v11`，用于判断本版数据是否已重建；重复启动保持幂等。

### 3.20 `banner` 首页轮播图

`banner` 存放首页顶部推荐位，后台可上下架、调整排序，前台 `/portal/banners` 与首页聚合按 `sort` 升序读取启用项：

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK, AUTO | 轮播图 id |
| title | VARCHAR(120) | NOT NULL | 主标题 |
| subtitle | VARCHAR(200) |  | 副标题 |
| image_url | VARCHAR(255) |  | 本地配图路径 `assets/images/...` |
| link_url | VARCHAR(255) |  | 点击跳转的站内链接 |
| city_code | VARCHAR(20) | DEFAULT '' | 所属城市；空串表示全国通用 |
| sort | INT | DEFAULT 0 | 展示顺序，越小越靠前 |
| status | TINYINT | DEFAULT 1 | 1 展示 / 0 下架 |
| create_time | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP | 创建时间 |

---

## 4. 种子数据

由 `data.sql` 在每次启动时 `MERGE INTO ... KEY(id)` 幂等写入基础数据，`GlobalDataSeeder` 首次启动再重建全国数据：

| 表 | 最终行数 | 说明 |
|---|---|---|
| admin | 1 | `admin / 123456` |
| tenant_user | 50 | 4 个演示账号 + `user005`…`user050`，密码均 `123456` |
| house_type | 4 | 整租 / 合租 / 公寓 / 海景房 |
| house | 925 | 36 城；大连 50 套、其余 35 城各 25 套；190 套有唯一封面；1–4 居，1,000–8,000 元/月 |
| community | 190 | 大连 50 个 + 其余 35 城各 4 个；含均价、建成年代、物业费、唯一封面 |
| agent | 120 | 大连 50 位 + 其余 35 城各 2 位；含从业年限、成交、评分 |
| article | 85 | 6 个分类，每篇 3 段正文 |
| banner | 4 | 全国通用首页推荐位：海景 / 地铁通勤 / 品质小区 / AI 选房 |
| market_stat | 1776 | 36 城 × 区县 × 12 月（2025-12 至 2026-11） |
| favorite | 55 | 用于个人中心统计，随交互增长 |
| house_comment | 74 | 房源评价，评分 3–5 |
| viewing_appointment | 68 | 待确认/已确认/已完成/已取消 |
| rent_order | 77 | 待确认到已完成各状态 |
| rental_demand | 50 | 待匹配/已匹配/已关闭 |
| operation_log | 8+ | 后台操作记录，随演示继续增长 |
| ai_run | 15 | AI 调用样例与真实调用 |
| ai_contract_review | 3 | 合同审查样例与真实调用 |
| poi | 190 | 36 城地标，用于通勤估算与周边分组 |
| ai_knowledge_chunk | 15 | 启动时由 `KnowledgeRetriever#seedIfEmpty` 从 `knowledge/dalian-rental-faq.md` 切块写入 |
| seed_meta | 10 | 历史自举标记；当前 `global-v11` |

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

启动日志出现 `DatabaseSequenceInitializer` 校正 21 张表、`GlobalDataSeeder` 写入 `global-v11` 标记、RAG 知识表写入 15 个 chunk 即成功（可查 `SELECT COUNT(*) FROM ai_knowledge_chunk`）。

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
3. 执行 `server/src/main/resources/db/mysql/data.sql`。
4. 使用 `--spring.profiles.active=mysql` 启动，或在 `application-mysql.yml` 填写连接。
5. 注意 H2 的 `MERGE INTO ... KEY(id)` 语法在 MySQL 需改为 `INSERT ... ON DUPLICATE KEY UPDATE`；`schema.sql` 的字段类型已兼容 MySQL。

> 交付物中另附一份全量可重建脚本 `docs/sql/yueju_rental.sql`（mysqldump 导出，含 `CREATE DATABASE` 与全部表结构、种子及业务数据），在 MySQL 8 中直接 source 该文件即可恢复整套库。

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
| 序列不冲突 | 启动 `MAX(id)+1` 校正 21 张表，避免固定 `ALTER TABLE` 与真实数据冲突 |

---

## 7. 验证 SQL

```sql
SELECT COUNT(*) FROM city;                  -- 36
SELECT COUNT(*) FROM community;             -- 190（大连 50 + 其他 35 城各 4）
SELECT COUNT(*) FROM agent;                 -- 120（大连 50 + 其他 35 城各 2）
SELECT COUNT(*) FROM article;               -- 85
SELECT COUNT(*) FROM market_stat;           -- 1776
SELECT COUNT(*) FROM poi;                   -- 190
SELECT COUNT(*) FROM house;                 -- 925
SELECT COUNT(DISTINCT cover_img) FROM house;-- 190（非空 190）
SELECT COUNT(*) FROM favorite;              -- 50
SELECT COUNT(*) FROM rent_order;            -- 50
SELECT COUNT(*) FROM house_comment;         -- 50
SELECT COUNT(*) FROM viewing_appointment;   -- 50
SELECT city_code, COUNT(*) FROM house GROUP BY city_code ORDER BY COUNT(*) DESC;
SELECT COUNT(*) FROM ai_run;                -- 运行后持续增长
SELECT status, COUNT(*) FROM rent_order GROUP BY status;
```

> 2026-12-03 更新：种子 `global-v12`，36 城 925 套（大连 50、其余各 25），190 个唯一封面，其余房源 `cover_img` 为空；`gallery` 追加厨房/卫生间/卧室/冰箱配套图；POI 接口返回 `lat`/`lng` 供详情页地图标注。
>
> 2026-11-27 历史口径：36 城、148 区县、155 套房、155 个唯一封面；大连 50 套，其余 35 城各 3 套。种子标记为 `global-v11`，大连小区与经纪人全量加载，房源分布到 8 个区县。

---

> 数据库不是“给前端凑数”的 JSON 仓库：房源、订单、评价、AI 审计之间有一致的业务语义，后台的每个图表都能追到一条 SQL。

