# -*- coding: utf-8 -*-
"""首页推荐扩充：每城置顶 12 套；缺封面的推荐房从保留图池轮转补封面，并同步图集首图。"""
import os, json, subprocess, collections, glob

ROOT = r"E:\hight  page\大作业"
IMG = os.path.join(ROOT, "web", "assets", "images")
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
PER_CITY = 12

def q(sql):
    r = subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", sql],
                        capture_output=True, text=True, encoding="utf-8")
    return r.stdout

# 保留图池：AI cover 优先，合格实景补足
pool = ["listings/" + os.path.basename(p)
        for p in sorted(glob.glob(IMG + "/listings/cover-*.jpg"))]
for line in open(os.path.join(ROOT, "scripts", "keep_real.txt"), encoding="utf-8"):
    s = line.strip()
    if s and not s.startswith("#"):
        pool.append(s if "/" in s else "listings/" + s)

rows = q("USE yueju_rental; SELECT id, city_code, featured, IFNULL(cover_img,''), IFNULL(gallery,'') "
         "FROM house WHERE status=1 ORDER BY city_code, featured DESC, publish_time DESC, id").strip().splitlines()
by_city = collections.defaultdict(list)
for line in rows:
    p = line.split("\t")
    if len(p) < 5:
        continue
    by_city[p[1]].append({"id": int(p[0]), "featured": int(p[2]),
                          "cover": p[3], "gallery": p[4]})

featured_ids, cover_updates = [], []
pi = 0
for city, houses in by_city.items():
    pick = houses[:PER_CITY]
    used = set()
    for h in pick:
        featured_ids.append(h["id"])
        if h["cover"]:
            used.add(h["cover"].split("assets/images/")[-1])
    for h in pick:
        if h["cover"]:
            continue
        # 选一张本城 12 套里还没用过的保留图
        rel = None
        for _ in range(len(pool) * 2):
            cand = pool[pi % len(pool)]
            pi += 1
            if cand not in used:
                rel = cand
                break
        if rel is None:
            rel = pool[pi % len(pool)]
            pi += 1
        used.add(rel)
        cover = "assets/images/" + rel
        gallery = h["gallery"]
        if gallery:
            new_gallery = cover + "," + gallery
        else:
            new_gallery = cover
        cover_updates.append((h["id"], cover, new_gallery))

sql = ["USE yueju_rental;"]
sql.append("UPDATE house SET featured = 0 WHERE status = 1;")
sql.append("UPDATE house SET featured = 1 WHERE id IN (%s);" % ",".join(str(i) for i in featured_ids))
for hid, cover, gallery in cover_updates:
    sql.append(f"UPDATE house SET cover_img = '{cover}', gallery = '{gallery}' WHERE id = {hid};")

out = os.path.join(ROOT, "scripts", "_audit", "featured-expand.sql")
open(out, "w", encoding="utf-8").write("\n".join(sql) + "\n")
print("置顶房源:", len(featured_ids), "补封面:", len(cover_updates), "->", out)
