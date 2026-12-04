"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
build-final-listings.py：把多模态审核通过的房源图复制为唯一编号，并生成 credits。
"""
import json
import shutil
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web" / "assets" / "images"
AUDIT = ROOT / "scripts" / "_audit" / "vision-audit.jsonl"
OUT = WEB / "listings"
OUT.mkdir(parents=True, exist_ok=True)

credits = {}
for folder in ("rooms", "rooms2"):
    path = WEB / folder / "credits.json"
    if not path.exists():
        continue
    for row in json.loads(path.read_text(encoding="utf-8")):
        credits[row["name"]] = row

rows = [json.loads(line) for line in AUDIT.read_text(encoding="utf-8").splitlines() if line.strip()]
accepted = [row for row in rows if row.get("ok")]

# 同一张原图只保留一次（credits 里有 sha256）
seen = set()
selected = []
for row in accepted:
    source = Path(row["path"])
    meta = credits.get(source.name, {})
    digest = meta.get("hash") or source.name
    if digest in seen:
        continue
    seen.add(digest)
    selected.append((source, meta))

for old in OUT.glob("listing-*.jpg"):
    old.unlink()

final = []
for index, (source, meta) in enumerate(selected, start=1):
    name = f"listing-{index:03d}.jpg"
    target = OUT / name
    shutil.copy2(source, target)
    final.append({
        "name": name,
        "source": str(source.relative_to(WEB.parent.parent)),
        "title": meta.get("title", source.name),
        "page": meta.get("page", ""),
        "license": meta.get("license", ""),
        "artist": meta.get("artist", ""),
        "hash": meta.get("hash", ""),
        "bytes": target.stat().st_size,
    })

(OUT / "credits.json").write_text(json.dumps(final, ensure_ascii=False, indent=2), encoding="utf-8")
(ROOT / "scripts" / "_audit" / "final-listings.json").write_text(
    json.dumps(final, ensure_ascii=False, indent=2), encoding="utf-8")
(ROOT / "server" / "src" / "main" / "resources" / "data" / "room-images.txt").write_text(
    "\n".join(item["name"] for item in final) + "\n", encoding="utf-8")

cols, cell = 8, 190
rows_count = max(1, (len(final) + cols - 1) // cols)
sheet = Image.new("RGB", (cols * cell, rows_count * (cell + 22)), "white")
draw = ImageDraw.Draw(sheet)
for i, item in enumerate(final):
    image = Image.open(OUT / item["name"]).convert("RGB")
    image.thumbnail((cell, cell))
    x = (i % cols) * cell
    y = (i // cols) * (cell + 22)
    sheet.paste(image, (x, y))
    draw.text((x + 3, y + cell + 4), item["name"], fill="black")
sheet.save(r"C:\Users\12836\AppData\Local\Temp\listings-sheet.jpg", quality=82)
print(f"accepted={len(accepted)} unique={len(final)}")
