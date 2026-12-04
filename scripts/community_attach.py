# -*- coding: utf-8 -*-
"""给零房源的新增小区各挂 2 套本城房源，避免首页出现空小区。"""
import os, subprocess, collections

ROOT = r"E:\hight  page\大作业"
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

def q(sql):
    return subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", "USE yueju_rental; " + sql],
                          capture_output=True, text=True, encoding="utf-8").stdout

sql = ["USE yueju_rental;", "START TRANSACTION;"]
empty = q("SELECT city_code, id FROM community c WHERE NOT EXISTS "
          "(SELECT 1 FROM house h WHERE h.community_id=c.id) ORDER BY city_code, id;").strip().splitlines()
by_empty = collections.defaultdict(list)
for r in empty:
    code, cid = r.split("\t")
    by_empty[code].append(cid)

for code, cids in by_empty.items():
    houses = q(f"SELECT id FROM house WHERE city_code='{code}' ORDER BY id;").strip().splitlines()
    hi = 0
    for cid in cids:
        for _ in range(2):
            if hi < len(houses):
                sql.append(f"UPDATE house SET community_id={cid} WHERE id={houses[hi]};")
                hi += 1
sql.append("COMMIT;")

out = os.path.join(ROOT, "scripts", "_audit", "community-attach.sql")
os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, "w", encoding="utf-8").write("\n".join(sql) + "\n")
print(f"空小区 {sum(len(v) for v in by_empty.values())} 个，挂房 SQL -> {out}")
