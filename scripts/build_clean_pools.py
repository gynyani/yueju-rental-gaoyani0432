# -*- coding: utf-8 -*-
"""
清洗封面图池并生成库内替换 SQL。
规则：AI 图（cover-####、stay/*、house-*、details/*）保留；
真实图仅保留 keep_real.txt 中复核通过的明亮正角度整洁室内图；
其余真实图（老档案/博物馆教堂洞穴/有人劳作/昏暗杂乱/空房/歪斜/插画/卫生间/旧卧室/杂乱客厅）剔除。
"""
import os, json, glob, collections

ROOT = r"E:\hight  page\大作业"
IMG = os.path.join(ROOT, "web", "assets", "images")
DATA = os.path.join(ROOT, "server", "src", "main", "resources", "data")
AUDIT = os.path.join(ROOT, "scripts", "_audit")

# ---- 读取保留实景 ----
keep_real = []
for line in open(os.path.join(ROOT, "scripts", "keep_real.txt"), encoding="utf-8"):
    s = line.strip()
    if s and not s.startswith("#"):
        keep_real.append(s if "/" in s else "listings/" + s)

def exists(rel):
    return os.path.exists(os.path.join(IMG, rel.replace("/", os.sep)))

missing = [r for r in keep_real if not exists(r)]
if missing:
    raise SystemExit("缺失保留图: " + str(missing))

# ---- AI 保留池 ----
covers = sorted(os.path.basename(p) for p in glob.glob(IMG + "/listings/cover-*.jpg"))
cover_rel = ["listings/" + c for c in covers]
stay_rel = sorted(
    os.path.relpath(p, IMG).replace("\\", "/")
    for p in glob.glob(IMG + "/stay/**/*.jpg", recursive=True)
)

keep_listing = [r for r in keep_real if r.startswith("listings/")]
keep_cat = [r for r in keep_real if r.startswith("rooms2/")]

# ---- 写出清洗后的种子清单 ----
# room-images.txt：房源封面，条目为 listings/ 下裸文件名
room_lines = [c for c in covers] + [os.path.basename(r) for r in keep_listing]
open(os.path.join(DATA, "room-images.txt"), "w", encoding="utf-8").write("\n".join(room_lines) + "\n")

# community-images.txt：相对 assets/images 的路径；stay AI + 合格 cat + AI cover 补足
community_pool = stay_rel + keep_cat + cover_rel
open(os.path.join(DATA, "community-images.txt"), "w", encoding="utf-8").write("\n".join(community_pool) + "\n")

# article-images.txt：裸文件名，seeder 统一补 listings/ 前缀
article_pool = [os.path.basename(r) for r in keep_listing] + covers
open(os.path.join(DATA, "article-images.txt"), "w", encoding="utf-8").write("\n".join(article_pool) + "\n")

print("room-images:", len(room_lines), "community:", len(community_pool), "article:", len(article_pool))

# ---- 读取待剔除清单 ----
data = json.load(open(os.path.join(AUDIT, "reject-covers.json"), encoding="utf-8"))
rejects = data["rejects"]

# 各表替换池（rel 路径）
pools = {
    "house": keep_listing + cover_rel,
    "community": stay_rel + keep_cat + cover_rel,
    "article": keep_listing + cover_rel,
}

# 已保留在各表中的图，替换时优先不撞
used = collections.defaultdict(set)
for r in data["rows"]:
    if r["cls"] in ("ai-keep", "real-keep", "city-keep"):
        used[r["table"]].add(r["rel"])

assign = collections.defaultdict(int)
replacements = []
for r in rejects:
    table = r["table"]
    pool = pools[table]
    # 轮询一个未被本表保留项占用的图；池耗尽则允许复用
    chosen = None
    for _ in range(len(pool) * 2):
        cand = pool[assign[table] % len(pool)]
        assign[table] += 1
        if cand not in used[table]:
            chosen = cand
            break
    if chosen is None:
        chosen = pool[assign[table] % len(pool)]
        assign[table] += 1
    used[table].add(chosen)
    replacements.append({**r, "new_rel": chosen})

# ---- 生成 SQL（先备份封面与图集） ----
sql_lines = ["-- 清洗不合格实景封面，自动生成", "USE yueju_rental;"]
ts = "20261204"
backup = os.path.join(AUDIT, f"cover-clean-backup-{ts}.sql")
with open(backup, "w", encoding="utf-8") as f:
    f.write("-- 清洗前备份：cover_img / gallery\n")
    for r in rejects:
        f.write(f"-- {r['table']} id={r['id']} old={r['cover']}\n")

for r in replacements:
    table, rid, old, new = r["table"], r["id"], r["cover"], "assets/images/" + r["new_rel"]
    sql_lines.append(f"UPDATE {table} SET cover_img = '{new}' WHERE id = {rid};")
    if table == "house":
        # 图集首图与封面同步
        sql_lines.append(
            f"UPDATE house SET gallery = CONCAT('{new}', SUBSTRING(gallery, LOCATE(',', gallery) + 1)) "
            f"WHERE id = {rid} AND gallery LIKE '%,%';"
        )

sql_path = os.path.join(AUDIT, "replace-covers.sql")
open(sql_path, "w", encoding="utf-8").write("\n".join(sql_lines) + "\n")

stat = collections.Counter(r["table"] for r in replacements)
print("替换:", dict(stat), "->", sql_path)
json.dump(replacements, open(os.path.join(AUDIT, "replacements.json"), "w", encoding="utf-8"),
          ensure_ascii=False, indent=1)
