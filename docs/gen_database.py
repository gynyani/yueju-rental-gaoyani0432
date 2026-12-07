# -*- coding: utf-8 -*-
"""生成 database.md：表结构执行顺序、每表真实测试数据、JSON 文件结构说明。"""
import json
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

META = json.loads(Path(r"E:\hight  page\大作业\docs\db_snapshot.json").read_text(encoding="utf-8"))
OUT = Path(r"E:\hight  page\大作业\docs\24001010432-高亚妮-database.md")

KEY_COLS = {
    "city": "`code` 城市键，`districts` 存区县 JSON 数组字符串",
    "house": "`city_code` + `district` 定位，`monthly_rent` 参与预算筛选，`featured` 控制首页推荐位，`lat/lng` 用于地图标注",
    "community": "`avg_unit_price`、`rent_avg` 用于小区卡片",
    "agent": "`deals`、`rating` 参与经纪人排序",
    "article": "`category` 分类，`city_code` 分城市，`views` 阅读量",
    "market_stat": "`district` + `month` 唯一，行情折线图数据源",
    "banner": "`sort` 控制轮播顺序，`city_code` 为空表示全站",
    "poi": "`type` 分交通 / 商圈 / 地标 / 景区，详情页地图打点",
    "ai_run": "`feature` 区分功能，`prompt_version` 记录提示词版本，`trace_json` 存完整调用链",
    "ai_knowledge_chunk": "RAG 检索的最小单元，`keywords` 用于关键词召回",
    "favorite": "`(user_id, house_id)` 唯一约束防重复收藏",
    "rent_order": "`order_no` 唯一，`status` 1 待确认 / 2 已确认 / 3 已取消",
    "viewing_appointment": "`visit_date` + `time_slot` 预约时段",
    "house_comment": "`is_show` 控制前台是否展示",
    "tenant_user": "`password` 存加盐摘要，`status` 1 正常 / 0 禁用",
    "admin": "管理员账号，`password` 同规则",
    "house_type": "整租 / 合租 / 公寓 / 床位",
    "rental_demand": "`budget_min` / `budget_max` 预算区间",
    "operation_log": "后台增删改的操作留痕",
    "seed_meta": "种子脚本执行标记，避免重复灌数据",
    "ai_contract_review": "`risk_score` 与 `result_json` 保存整份审查结果",
}

buf = []
buf.append("# 悦居 · 全国租房平台 数据库文档\n\n")
buf.append("**姓名：高亚妮　学号：24001010432**\n\n")

buf.append("## 一、数据源路径说明\n\n")
buf.append("项目采用 **全栈（A 路径）**：Spring Boot 3 + MyBatis-Plus/JdbcTemplate + MySQL 8.0，"
           "建表脚本 `server/src/main/resources/db/schema.sql`，种子数据 `db/data.sql`（H2）与 `db/mysql/data.sql`（MySQL）。"
           "为便于老师在没有 MySQL 的环境下复核数据，另外导出了一份同结构 JSON（`24001010432-高亚妮.json`），"
           "其结构见第三节，可直接对应路径 C 的 JSON 要求。\n\n")
buf.append("| 交付文件 | 内容 |\n| --- | --- |\n")
buf.append("| `24001010432-高亚妮.sql` | MySQL 导出：21 张表结构 + 全部测试数据（含注释，可直接导入） |\n")
buf.append("| `24001010432-高亚妮.json` | 同结构 JSON：表名 → 列名 → 行数据，每表带行数统计 |\n")
buf.append("| `24001010432-高亚妮-database.md` | 本文档：执行顺序、表说明、测试数据样例、JSON 结构 |\n\n")

buf.append("## 二、建表脚本执行顺序\n\n")
buf.append("脚本按“字典表 → 主表 → 关系表 → 日志/AI 表”的顺序编写，无外键强约束，"
           "但插入顺序保证引用字段可读；`CREATE TABLE IF NOT EXISTS` 保证可重复执行。\n\n")
order = [
    ("1", "city", "字典"), ("2", "admin", "字典"), ("3", "tenant_user", "字典"),
    ("4", "house_type", "字典"), ("5", "community", "主数据"), ("6", "agent", "主数据"),
    ("7", "poi", "主数据"), ("8", "house", "主数据（依赖 house_type / community / agent）"),
    ("9", "banner", "主数据"), ("10", "article", "主数据"), ("11", "market_stat", "统计"),
    ("12", "favorite", "关系表"), ("13", "viewing_appointment", "关系表"),
    ("14", "rent_order", "关系表"), ("15", "house_comment", "关系表"),
    ("16", "rental_demand", "关系表"), ("17", "operation_log", "日志"),
    ("18", "ai_run", "AI 记录"), ("19", "ai_knowledge_chunk", "AI 知识库"),
    ("20", "ai_contract_review", "AI 结果"), ("21", "seed_meta", "初始化标记"),
]
buf.append("| 顺序 | 表名 | 类别 |\n| --- | --- | --- |\n")
for idx, table, kind in order:
    buf.append(f"| {idx} | `{table}` | {kind} |\n")

buf.append("\n## 三、各表说明与测试数据\n\n")
buf.append("下表行数为 2026-12-07 本机 MySQL 实测（`SELECT COUNT(*)`），样例取自真实数据。\n\n")

for idx, (table, kind) in enumerate([(t, k) for _, t, k in order], 1):
    info = META[table]
    buf.append(f"### {idx}. `{table}`（{info['count']} 行）\n\n")
    buf.append(f"{info['desc']}。")
    if table in KEY_COLS:
        buf.append(f"关键字段：{KEY_COLS[table]}。")
    buf.append(f"<br>共 {len(info['columns'])} 列：`" + "`、`".join(info["columns"]) + "`。\n\n")
    samples = info["samples"]
    if samples:
        cols = list(samples[0].keys())
        buf.append("| " + " | ".join(cols) + " |\n")
        buf.append("| " + " | ".join("---" for _ in cols) + " |\n")
        for row in samples:
            cells = []
            for c in cols:
                v = str(row.get(c, ""))
                v = v.replace("|", "\\|").replace("\n", " ")
                cells.append((v[:46] + "…") if len(v) > 46 else v)
            buf.append("| " + " | ".join(cells) + " |\n")
        buf.append("\n")
    else:
        buf.append("（该表暂无数据，属正常：后台账号由初始化脚本创建，操作日志随操作产生。）\n\n")

buf.append("## 四、JSON 文件结构说明（`24001010432-高亚妮.json`）\n\n")
buf.append("```json\n{\n"
           "  \"project\": \"悦居 · 全国租房平台\",\n"
           "  \"student\": \"高亚妮\",\n"
           "  \"studentNo\": \"24001010432\",\n"
           "  \"exportedAt\": \"2026-12-07\",\n"
           "  \"source\": \"MySQL 8.0 / yueju_rental\",\n"
           "  \"tables\": {\n"
           "    \"house\": {\n"
           "      \"count\": 925,\n"
           "      \"columns\": [\"id\", \"type_id\", \"community_id\", \"…\"],\n"
           "      \"rows\": [{\"id\": \"1261\", \"title\": \"…\", \"monthly_rent\": \"2130\", \"…\": \"…\"}]\n"
           "    },\n"
           "    \"city\": {\"count\": 36, \"columns\": [], \"rows\": []}\n"
           "  }\n"
           "}\n```\n\n")
buf.append("- `tables` 的键与 MySQL 表名一一对应，共 21 个；\n"
           "- `columns` 为列顺序，与 `rows` 中对象的键一致，方便按下标还原表格；\n"
           "- `rows` 为快速预览用的前 3 行真实数据，全量数据在 `.sql` 文件中；\n"
           "- 数值列在 JSON 中统一以字符串保存，避免大整数精度丢失；前端展示时按需 `Number()` 转换。\n\n")

buf.append("## 五、初始化与复现\n\n")
buf.append("1. 新建库：`CREATE DATABASE yueju_rental DEFAULT CHARACTER SET utf8mb4;`\n"
           "2. 导入：`mysql -uroot -p yueju_rental < 24001010432-高亚妮.sql`\n"
           "3. 启动后端：`scripts\\start-api.ps1`（默认 MySQL profile，端口 8080，上下文 `/api`）\n"
           "4. 无 MySQL 时可用 H2 备用：`mvn spring-boot:run -Dspring-boot.run.profiles=h2`，"
           "数据目录 `server/data/yueju.mv.db`。\n")

OUT.write_text("".join(buf), encoding="utf-8")
print("written", OUT)