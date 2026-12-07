# -*- coding: utf-8 -*-
"""导出数据库结构与数据快照：生成 database.md 所需的行数/样例，以及 学号-姓名.json。"""
import json
import subprocess
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
DB = "yueju_rental"
OUT_JSON = Path(r"E:\hight  page\大作业\docs\24001010432-高亚妮.json")
OUT_META = Path(r"E:\hight  page\大作业\docs\db_snapshot.json")

TABLES = [
    ("city", "城市字典：36 个城市，code 作为全局筛选键"),
    ("admin", "管理员账号"),
    ("tenant_user", "租客账号"),
    ("house_type", "房源类型（整租 / 合租 / 公寓 / 床位）"),
    ("house", "房源主表，列表、详情、选房打分都读这张表"),
    ("favorite", "收藏关系，user_id + house_id 唯一"),
    ("viewing_appointment", "预约看房单"),
    ("rent_order", "租房订单"),
    ("house_comment", "房源评价"),
    ("rental_demand", "求租需求"),
    ("operation_log", "后台操作日志"),
    ("ai_run", "AI 调用记录：模型、耗时、token、提示词版本"),
    ("ai_knowledge_chunk", "RAG 知识库切片（大连租房 FAQ）"),
    ("ai_contract_review", "合同审查结果"),
    ("poi", "周边 POI 点：交通 / 商圈 / 地标 / 景区"),
    ("community", "小区档案"),
    ("banner", "首页轮播位"),
    ("agent", "经纪人"),
    ("article", "资讯文章"),
    ("market_stat", "行情统计（区 × 月）"),
    ("seed_meta", "种子数据版本标记"),
]


def run(sql):
    p = subprocess.run([MYSQL, "-uroot", "-proot", "--default-character-set=utf8mb4",
                        "-D", DB, "--batch", "--raw", "-e", sql],
                       capture_output=True, text=True, encoding="utf-8", errors="replace")
    if p.returncode != 0:
        raise RuntimeError(p.stderr[:400])
    return p.stdout


meta = {}
data = {}
for table, desc in TABLES:
    count = int(run(f"SELECT COUNT(*) FROM `{table}`;").splitlines()[1])
    rows_out = run(f"SELECT * FROM `{table}` LIMIT 3;").splitlines()
    header = rows_out[0].split("\t") if rows_out else []
    rows = [dict(zip(header, line.split("\t"))) for line in rows_out[1:]]
    samples = rows[:2]
    data[table] = rows
    meta[table] = {"desc": desc, "count": count, "columns": header, "samples": samples}
    print(f"{table:22} {count:>5} 行  列 {len(header)}")

OUT_META.write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
OUT_JSON.write_text(json.dumps({
    "project": "悦居 · 全国租房平台",
    "student": "高亚妮",
    "studentNo": "24001010432",
    "exportedAt": "2026-12-07",
    "source": "MySQL 8.0 / yueju_rental",
    "tables": {t: {"count": meta[t]["count"], "columns": meta[t]["columns"], "rows": data[t]}
               for t, _ in TABLES},
}, ensure_ascii=False, indent=2), encoding="utf-8")
print("written", OUT_META)
print("written", OUT_JSON)