# -*- coding: utf-8 -*-
"""对当前库内封面分类：AI保留 / 合格实景保留 / 待剔除实景；输出待替换清单。"""
import os, json, collections

ROOT = r"E:\hight  page\大作业"
TSV = os.path.join(ROOT, "scripts", "_audit", "current-covers.tsv")
KEEP = os.path.join(ROOT, "scripts", "keep_real.txt")
OUT = os.path.join(ROOT, "scripts", "_audit", "reject-covers.json")

keep_real = set()
for line in open(KEEP, encoding="utf-8"):
    s = line.strip()
    if s and not s.startswith("#"):
        keep_real.add(s if "/" in s else "listings/" + s)

def normalize(img):
    p = img.replace("\\", "/")
    p = p.split("assets/images/")[-1]
    return p

def classify(rel):
    d = rel.split("/")[0]
    if rel.startswith("cover-") or d in ("stay", "details", "listings") and rel.split("/")[-1].startswith("cover-"):
        return "ai-keep"
    if d in ("stay", "details"):
        return "ai-keep"
    if rel.startswith("house-") or d.startswith("district") or rel.startswith("hero-"):
        return "ai-keep"
    if d == "cities-final":
        return "city-keep"
    if rel in keep_real:
        return "real-keep"
    return "real-reject"

rows = []
for line in open(TSV, encoding="utf-8"):
    parts = line.strip().split("\t")
    if len(parts) < 3:
        continue
    table, rid, img = parts[0], parts[1], parts[2]
    rel = normalize(img)
    rows.append({"table": table, "id": int(rid), "cover": img, "rel": rel, "cls": classify(rel)})

stat = collections.defaultdict(collections.Counter)
for r in rows:
    stat[r["table"]][r["cls"]] += 1

for t, c in stat.items():
    print(t, dict(c))

rejects = [r for r in rows if r["cls"] == "real-reject"]
print("待剔除实景:", len(rejects))
bydir = collections.Counter(r["rel"].split("/")[0] for r in rejects)
print(bydir)
json.dump({"rows": rows, "rejects": rejects}, open(OUT, "w", encoding="utf-8"),
          ensure_ascii=False, indent=1)
