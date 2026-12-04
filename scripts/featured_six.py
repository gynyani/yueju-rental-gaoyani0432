# -*- coding: utf-8 -*-
"""回退到每城 6 套推荐位；封面客厅优先（合租主卧用卧室图）；图集只保留卧室 + 客厅复用图。

产出 _audit/featured-six.sql：
  1) 每城按 id 前 6 套 featured=1，其余 featured=0；
  2) 非合租主卧封面为卧室/厨房/不合格实景时，轮换换成客厅图；
  3) 图集重建为 封面,卧室配套,客厅复用，剔除厨房/卫生间/冰箱/旧细节图。
"""
import os, re, json, subprocess, collections

ROOT = r"E:\hight  page\大作业"
IMG = os.path.join(ROOT, "web", "assets", "images")
DATA = os.path.join(ROOT, "server", "src", "main", "resources", "data")
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
FEATURED_PER_CITY = 6

def q(sql):
    return subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", sql],
                           capture_output=True, text=True, encoding="utf-8").stdout

def read_lines(name):
    fp = os.path.join(DATA, name)
    return [l.strip() for l in open(fp, encoding="utf-8") if l.strip()]

# ---- VL 实景类型（区分客厅/餐厅/厨房/卧室）----
vl = {}
for n in ("vision-audit-strict.jsonl", "vision-audit.jsonl"):
    fp = os.path.join(ROOT, "scripts", "_audit", n)
    if os.path.exists(fp):
        for line in open(fp, encoding="utf-8"):
            if line.strip():
                r = json.loads(line)
                vl[os.path.basename(r["path"])] = r.get("type", "")

def is_bedroom_cover(fn):
    m = re.match(r"cover-(\d+)\.jpg", fn)
    return bool(m) and (int(m.group(1)) - 1) % 5 == 4

# ---- 图池：bare 文件名，均位于 listings/ ----
living_pool, bedroom_pool = [], []
for line in read_lines("room-images.txt"):
    fn = os.path.basename(line)
    fp = os.path.join(IMG, "listings", fn)
    if not os.path.exists(fp):
        continue
    if fn.startswith("cover-"):
        (bedroom_pool if is_bedroom_cover(fn) else living_pool).append(fn)
    else:
        t = vl.get(fn, "")
        if t == "厨房":
            continue  # 厨房实景不作封面
        living_pool.append(fn)

# ---- 卧室配套图（details/bedroom/...）----
bedroom_details = [l for l in read_lines("detail-images.txt") if l.startswith("bedroom/")]

def cover_rel(fn):
    return "assets/images/listings/" + fn

def scene_of(rel):
    if not rel:
        return "none"
    fn = rel.split("/")[-1]
    if "/details/" in rel:
        return rel.split("/details/")[1].split("/")[0]
    if fn.startswith("cover-"):
        return "bedroom" if is_bedroom_cover(fn) else "living"
    if "/stay/" in rel:
        return "kitchen" if "/kitchen/" in rel else "living"
    t = vl.get(fn, "")
    return {"客厅": "living", "餐厅": "living", "厨房": "kitchen", "卧室": "bedroom"}.get(t, "other")

rows = q("USE yueju_rental; SELECT id, city_code, layout, IFNULL(cover_img,''), IFNULL(gallery,'') "
         "FROM house ORDER BY city_code, id;").strip().splitlines()

houses = []
for line in rows:
    hid, city, layout, cover, gallery = line.split("\t")
    houses.append(dict(id=hid, city=city, layout=layout, cover=cover, gallery=gallery))

# 每城前 6 套置顶
by_city = collections.defaultdict(list)
for h in houses:
    by_city[h["city"]].append(h["id"])
featured_ids = set()
for city, ids in by_city.items():
    featured_ids.update(ids[:FEATURED_PER_CITY])

li, bi = 0, 0
changes = []
cover_swaps = 0
for h in houses:
    wanted = "bedroom" if h["layout"] == "合租主卧" else "living"
    cur = scene_of(h["cover"])
    cover = h["cover"]
    if h["cover"] and cur == wanted:
        pass  # 场景已匹配，保留
    elif h["cover"] and wanted == "living" and cur == "living":
        pass
    else:
        # 需要换图：合租主卧优先卧室池，否则客厅池；池子不足时回退另一池
        pool = bedroom_pool if wanted == "bedroom" else living_pool
        alt = living_pool if wanted == "bedroom" else bedroom_pool
        if not pool:
            pool = alt
        if pool:
            fn = pool[li % len(pool)] if pool is living_pool else pool[bi % len(pool)]
            if pool is living_pool:
                li += 1
            else:
                bi += 1
            new_cover = cover_rel(fn)
            if new_cover != cover:
                cover_swaps += 1
            cover = new_cover
        elif alt:
            fn = alt[li % len(alt)]
            li += 1
            cover = cover_rel(fn)

    # 图集重建：封面 + 卧室配套 + 客厅复用，去掉厨卫冰箱
    parts = [cover] if cover else []
    if bedroom_details:
        bd = bedroom_details[int(h["id"]) % len(bedroom_details)]
        parts.append("assets/images/details/" + bd)
    if living_pool:
        live = living_pool[(int(h["id"]) * 7) % len(living_pool)]
        live_rel = cover_rel(live)
        if live_rel not in parts:
            parts.append(live_rel)
    gallery = ",".join(p for p in parts if p)

    feat = 1 if h["id"] in featured_ids else 0
    changes.append((h["id"], feat, cover, gallery))

# ---- 生成 SQL ----
sql_lines = ["USE yueju_rental;", "START TRANSACTION;"]
for hid, feat, cover, gallery in changes:
    sql_lines.append(
        f"UPDATE house SET featured={feat}, cover_img={cover!r}, gallery={gallery!r} WHERE id={hid};")
sql_lines.append("COMMIT;")

os.makedirs(os.path.join(ROOT, "scripts", "_audit"), exist_ok=True)
out = os.path.join(ROOT, "scripts", "_audit", "featured-six.sql")
with open(out, "w", encoding="utf-8") as f:
    f.write("\n".join(sql_lines) + "\n")

print(f"房源 {len(houses)} 套；置顶 {len(featured_ids)} 套；封面换图 {cover_swaps} 张")
print(f"客厅池 {len(living_pool)}，卧室池 {len(bedroom_pool)}，卧室配套 {len(bedroom_details)}")
print("SQL ->", out)
