"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
build-final-v2.py：以第二轮严格审核结果为准，重编号 131 张唯一房源图。
"""
import json
import shutil
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web"
IMAGES = WEB / "assets" / "images"
OUT = IMAGES / "listings"
ORIGINAL = ROOT / "scripts" / "_audit" / "final-listings.json"
STRICT = ROOT / "scripts" / "_audit" / "vision-audit-strict.jsonl"

original = {item["name"]: item for item in json.loads(ORIGINAL.read_text(encoding="utf-8"))}
strict = {}
for line in STRICT.read_text(encoding="utf-8").splitlines():
    if line.strip():
        row = json.loads(line)
        strict[Path(row["path"]).name] = row

selected = []
seen = set()
for old_name, item in original.items():
    review = strict.get(old_name)
    if not review or not review.get("ok"):
        continue
    digest = item.get("hash") or old_name
    if digest in seen:
        continue
    seen.add(digest)
    selected.append(item)

for old in OUT.glob("listing-*.jpg"):
    old.unlink(missing_ok=True)

final = []
for index, item in enumerate(selected, start=1):
    name = f"listing-{index:03d}.jpg"
    source = WEB / item["source"]
    shutil.copy2(source, OUT / name)
    final.append({
        "name": name,
        "source": item["source"],
        "title": item.get("title", ""),
        "page": item.get("page", ""),
        "license": item.get("license", ""),
        "artist": item.get("artist", ""),
        "hash": item.get("hash", ""),
        "bytes": (OUT / name).stat().st_size,
    })

(OUT / "credits.json").write_text(json.dumps(final, ensure_ascii=False, indent=2), encoding="utf-8")
(ROOT / "scripts" / "_audit" / "final-listings.json").write_text(json.dumps(final, ensure_ascii=False, indent=2), encoding="utf-8")
(ROOT / "server" / "src" / "main" / "resources" / "data" / "room-images.txt").write_text(
    "\n".join(item["name"] for item in final) + "\n", encoding="utf-8")

cols, cell = 8, 190
row_count = max(1, (len(final) + cols - 1) // cols)
sheet = Image.new("RGB", (cols * cell, row_count * (cell + 22)), "white")
draw = ImageDraw.Draw(sheet)
for i, item in enumerate(final):
    image = Image.open(OUT / item["name"]).convert("RGB")
    image.thumbnail((cell, cell))
    x = (i % cols) * cell
    y = (i // cols) * (cell + 22)
    sheet.paste(image, (x, y))
    draw.text((x + 3, y + cell + 4), item["name"], fill="black")
sheet.save(r"C:\Users\12836\AppData\Local\Temp\listings-v2-sheet.jpg", quality=82)
print(f"selected={len(final)}")
