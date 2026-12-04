# -*- coding: utf-8 -*-
"""统计当前房源封面/图集的场景分布，为客厅优先的封面调整做依据。"""
import os, json, subprocess, collections

ROOT = r"E:\hight  page\大作业"
IMG = os.path.join(ROOT, "web", "assets", "images")
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

def q(sql):
    return subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", sql],
                          capture_output=True, text=True, encoding="utf-8").stdout

# credits：cover 场景
cr = json.load(open(os.path.join(IMG, "listings", "credits.json"), encoding="utf-8"))
credit_scene = {}
for x in cr:
    fn = os.path.basename(x["name"])
    p = x.get("prompt", "").lower()
    credit_scene[fn] = "bedroom" if "bedroom" in p else "living"

# VL 审查实景类型
vl = {}
for name in ("vision-audit-strict.jsonl", "vision-audit.jsonl"):
    fp = os.path.join(ROOT, "scripts", "_audit", name)
    if os.path.exists(fp):
        for line in open(fp, encoding="utf-8"):
            if line.strip():
                r = json.loads(line)
                vl[os.path.basename(r["path"])] = r.get("type", "")

def scene_of(rel):
    d, fn = rel.split("/")[0], rel.split("/")[-1]
    if fn.startswith("cover-"):
        return credit_scene.get(fn, "living")
    if d == "stay":
        return "kitchen" if "/kitchen/" in rel else "living"
    if d == "rooms2" or d == "listings":
        t = vl.get(fn, "")
        if t in ("客厅", "餐厅"): return "living"
        if t == "厨房": return "kitchen"
        if t == "卧室": return "bedroom"
        return "other"
    return "other"

rows = q("USE yueju_rental; SELECT id, layout, cover_img, IFNULL(gallery,'') FROM house "
         "WHERE cover_img IS NOT NULL AND cover_img<>'';").strip().splitlines()
cover_scene = collections.Counter()
gallery_scene = collections.Counter()
by_layout = collections.defaultdict(collections.Counter)
for line in rows:
    hid, layout, cover, gallery = line.split("\t")
    cs = scene_of(cover.split("assets/images/")[-1])
    cover_scene[cs] += 1
    by_layout[layout][cs] += 1
    for g in gallery.split(","):
        g = g.strip()
        if g:
            gallery_scene[scene_of(g.split("assets/images/")[-1])] += 1

print("封面场景:", dict(cover_scene))
print("图集场景:", dict(gallery_scene))
for lay, cc in by_layout.items():
    print(lay, dict(cc))
