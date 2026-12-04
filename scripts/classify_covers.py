# -*- coding: utf-8 -*-
"""合并 VL 审查、倾斜角与硬规则，生成合格实景候选清单与复查联系表。"""
import json, os, glob, re, math
from PIL import Image, ImageDraw, ImageFont

ROOT = r"E:\hight  page\大作业"
BASE = os.path.join(ROOT, "web", "assets", "images")
AUDIT = os.path.join(ROOT, "scripts", "_audit")
OUT = os.path.join(ROOT, "scripts", "audit-sheets", "candidates")
os.makedirs(OUT, exist_ok=True)

def load_jsonl(p):
    d = {}
    if not os.path.exists(p): return d
    for line in open(p, encoding="utf-8"):
        if line.strip():
            r = json.loads(line)
            d[os.path.basename(r["path"])] = r
    return d

strict = load_jsonl(os.path.join(AUDIT, "vision-audit-strict.jsonl"))
broad = load_jsonl(os.path.join(AUDIT, "vision-audit.jsonl"))
tilt = json.load(open(os.path.join(AUDIT, "tilt-existing.json"), encoding="utf-8"))

def tilt_of(rel):
    for k, v in tilt.items():
        if k.endswith(rel.replace("\\", "/")):
            return v if isinstance(v, (int, float)) else None
    return None

ALLOW_TYPE = {"客厅", "餐厅", "厨房"}
HARD_REJECT_PREFIX = ("cover-",)
HARD_REJECT_DIR = ("stay", "details")

candidates, rejected = [], []
for p in sorted(glob.glob(BASE + "/**/*.jpg", recursive=True)):
    rel = os.path.relpath(p, BASE).replace("\\", "/")
    d, fn = rel.split("/", 1) if "/" in rel else ("", rel)
    name = os.path.splitext(fn)[0]
    # 硬规则：AI 生成目录与文件
    if d in HARD_REJECT_DIR or fn.startswith(HARD_REJECT_PREFIX):
        rejected.append({"rel": rel, "reason": "AI生成目录/文件"})
        continue
    try:
        im = Image.open(p)
        if im.info.get("AIGC"):
            rejected.append({"rel": rel, "reason": "EXIF AIGC 标记"})
            continue
    except Exception:
        pass
    r = broad.get(fn) or strict.get(fn)
    t = tilt_of(rel)
    if not r:
        rejected.append({"rel": rel, "reason": "无 VL 审查记录"})
        continue
    if not r.get("ok"):
        rejected.append({"rel": rel, "reason": "VL 驳回:" + str(r.get("reason", ""))[:30]})
        continue
    if r.get("type") not in ALLOW_TYPE:
        rejected.append({"rel": rel, "reason": "非封面场景:" + str(r.get("type"))})
        continue
    if t is not None and t > 3.0:
        rejected.append({"rel": rel, "reason": f"倾斜 {t:.1f}°"})
        continue
    candidates.append({"rel": rel, "type": r["type"], "tilt": t, "reason": r.get("reason", "")[:30]})

# house-* 无 VL 记录，单独人工分批，先不进自动候选
house = [c for c in candidates if c["rel"].startswith("house-")]
candidates = [c for c in candidates if not c["rel"].startswith("house-")]

print("候选(自动):", len(candidates))
print("house 待人工:", len(house))
print("驳回:", len(rejected))

from collections import Counter
print(Counter(c["rel"].split("/")[0] for c in candidates))

json.dump({"candidates": candidates, "house": house, "rejected": rejected},
          open(os.path.join(OUT, "classify.json"), "w", encoding="utf-8"),
          ensure_ascii=False, indent=1)

# 联系表：候选
COLS, ROWS = 5, 5
TW, TH, LAB = 220, 150, 20
try:
    FONT = ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 13)
except Exception:
    FONT = ImageFont.load_default()

def sheet(items, prefix):
    per = COLS * ROWS
    for s in range(math.ceil(len(items) / per)):
        chunk = items[s*per:(s+1)*per]
        W, H = COLS*TW, ROWS*(TH+LAB)
        sh = Image.new("RGB", (W, H), (240, 240, 240))
        dr = ImageDraw.Draw(sh)
        for i, c in enumerate(chunk):
            r, col = divmod(i, COLS)
            x, y = col*TW, r*(TH+LAB)
            fp = os.path.join(BASE, c["rel"].replace("/", os.sep))
            try:
                im = Image.open(fp).convert("RGB")
                im.thumbnail((TW-6, TH-6))
                sh.paste(im, (x+(TW-im.width)//2, y+(TH-im.height)//2))
            except Exception:
                dr.text((x+6, y+6), "ERR", fill=(255,0,0), font=FONT)
            dr.rectangle([x, y+TH, x+TW-1, y+TH+LAB-1], fill=(30,30,30))
            dr.text((x+4, y+TH+2), os.path.basename(c["rel"]), fill=(255,255,255), font=FONT)
        sh.save(os.path.join(OUT, f"{prefix}-{s+1:02d}.jpg"), quality=88)

sheet(candidates, "cand")
sheet(house, "house")
print("sheets ->", OUT)
