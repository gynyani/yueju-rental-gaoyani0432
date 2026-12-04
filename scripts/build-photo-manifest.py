# -*- coding: utf-8 -*-
"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-03
build-photo-manifest.py：读取 gen-listing-photos.py 的生成日志，写出
- server/src/main/resources/data/room-images.txt（封面，按序号，一行一张）
- server/src/main/resources/data/detail-images.txt（配套图，形如 kitchen/kitchen-001.jpg）
- web/assets/images/listings/credits.json、web/assets/images/details/credits.json
并校验封面文件哈希唯一。
"""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
IMAGES = ROOT / "web" / "assets" / "images"
DATA = ROOT / "server" / "src" / "main" / "resources" / "data"
rows = {}
for line in (ROOT / "scripts" / "_audit" / "gen-log.jsonl").read_text(encoding="utf-8").splitlines():
    row = json.loads(line)
    if (IMAGES / row["name"]).exists():
        rows[row["name"]] = row
covers = sorted(r for r in rows if r.startswith("listings/cover-"))
details = sorted(r for r in rows if r.startswith("details/"))
hashes = [hashlib.sha256((IMAGES / r).read_bytes()).hexdigest() for r in covers]
assert len(hashes) == len(set(hashes)), "封面存在重复文件"
(DATA / "room-images.txt").write_text("\n".join(r.split("/", 1)[1] for r in covers) + "\n", encoding="utf-8")
(DATA / "detail-images.txt").write_text("\n".join(r.split("/", 1)[1] for r in details) + "\n", encoding="utf-8")
for folder, names in (("listings", covers), ("details", details)):
    (IMAGES / folder / "credits.json").write_text(
        json.dumps([rows[n] for n in names], ensure_ascii=False, indent=2), encoding="utf-8")
print("covers", len(covers), "details", len(details))
