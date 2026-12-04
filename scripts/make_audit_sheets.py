# -*- coding: utf-8 -*-
"""按目录生成带文件名标注的联系表，便于逐张审查封面图质量。"""
import os, math, json
from PIL import Image, ImageDraw, ImageFont

BASE = r"E:\hight  page\大作业\web\assets\images"
OUT = r"E:\hight  page\大作业\scripts\audit-sheets"
os.makedirs(OUT, exist_ok=True)

GROUPS = {
    "listing": [("listings", f) for f in sorted(os.listdir(os.path.join(BASE, "listings"))) if f.startswith("listing-")],
    "cat":     [("rooms2", f) for f in sorted(os.listdir(os.path.join(BASE, "rooms2"))) if f.lower().endswith(".jpg")],
    "room":    [("rooms", f) for f in sorted(os.listdir(os.path.join(BASE, "rooms"))) if f.lower().endswith(".jpg")],
    "curated": ([("stay/living", f) for f in sorted(os.listdir(os.path.join(BASE, "stay", "living"))) if f.lower().endswith(".jpg")]
                + [("stay/kitchen", f) for f in sorted(os.listdir(os.path.join(BASE, "stay", "kitchen"))) if f.lower().endswith(".jpg")]
                + [("", f) for f in sorted(os.listdir(BASE)) if f.startswith("house-")]),
    "city":    [("cities-final", f) for f in sorted(os.listdir(os.path.join(BASE, "cities-final"))) if f.lower().endswith(".jpg")],
}

COLS, ROWS = 5, 5
TW, TH, LAB = 220, 150, 20
try:
    FONT = ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 14)
except Exception:
    FONT = ImageFont.load_default()

manifest = {}
for gname, items in GROUPS.items():
    per = COLS * ROWS
    sheets = math.ceil(len(items) / per)
    for s in range(sheets):
        chunk = items[s * per:(s + 1) * per]
        W, H = COLS * TW, ROWS * (TH + LAB)
        sheet = Image.new("RGB", (W, H), (240, 240, 240))
        draw = ImageDraw.Draw(sheet)
        cells = []
        for i, (sub, fn) in enumerate(chunk):
            r, c = divmod(i, COLS)
            x, y = c * TW, r * (TH + LAB)
            rel = f"{sub}/{fn}" if sub else fn
            p = os.path.join(BASE, rel.replace("/", os.sep))
            try:
                im = Image.open(p).convert("RGB")
                im.thumbnail((TW - 6, TH - 6))
                sheet.paste(im, (x + (TW - im.width) // 2, y + (TH - im.height) // 2))
            except Exception as e:
                draw.text((x + 6, y + 6), "ERR", fill=(255, 0, 0), font=FONT)
            draw.rectangle([x, y + TH, x + TW - 1, y + TH + LAB - 1], fill=(30, 30, 30))
            draw.text((x + 4, y + TH + 2), os.path.splitext(fn)[0], fill=(255, 255, 255), font=FONT)
            cells.append(rel)
        out = os.path.join(OUT, f"{gname}-{s+1:02d}.jpg")
        sheet.save(out, quality=88)
        manifest[f"{gname}-{s+1:02d}.jpg"] = cells
        print(out, len(chunk))

with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as f:
    json.dump(manifest, f, ensure_ascii=False, indent=1)
print("TOTAL", sum(len(v) for v in manifest.values()))
