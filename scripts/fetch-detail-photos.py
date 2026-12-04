# -*- coding: utf-8 -*-
"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-03
fetch-detail-photos.py：从 Wikimedia Commons 分类下载少量配套图（厨房、卫生间、卧室、洗衣机、冰箱），
只保留竖线倾斜 ≤ 1.2° 的端正照片，裁成 4:3 写入 web/assets/images/details/<类>/，
作者与许可证写入 details/credits.json。候选先写到 _audit/detail-candidates/ 供人工挑选。
用法：python scripts/fetch-detail-photos.py --per 36
"""
import argparse
import io
import json
import re
import sys
import time
from pathlib import Path

import requests
from PIL import Image, ImageOps

sys.path.insert(0, str(Path(__file__).resolve().parent))
from photo_tilt import tilt_degrees  # noqa: E402

API = "https://commons.wikimedia.org/w/api.php"
ROOT = Path(__file__).resolve().parent.parent
CAND = ROOT / "scripts" / "_audit" / "detail-candidates"
CATEGORIES = {
    "kitchen": ["Kitchens", "Modern kitchens", "Kitchens in apartments"],
    "bath": ["Bathrooms", "Modern bathrooms", "Bathrooms in apartments"],
    "bedroom": ["Bedrooms", "Modern bedrooms"],
    "laundry": ["Washing machines", "Front-loading washing machines", "Laundry rooms"],
    "fridge": ["Refrigerators", "Refrigerators in kitchens"],
}
BAD = ["museum", "palace", "castle", "church", "hotel", "advert", "poster", "diagram", "drawing", "logo",
       "store", "shop", "factory", "exhibition", "historic", "18", "19th", "plan", "ruin", "abandoned",
       "prison", "ship", "train", "camp", "hospital", "barracks", "statue", "painting"]
SESSION = requests.Session()
SESSION.headers.update({"User-Agent": "YuejuCourseProject/1.0 (educational)"})


def api(params):
    for attempt in range(4):
        try:
            r = SESSION.get(API, params=params, timeout=40)
            if r.status_code == 429:
                time.sleep(5 + attempt * 5)
                continue
            r.raise_for_status()
            return r.json()
        except Exception:
            time.sleep(2 + attempt * 2)
    return {}


def members(cat):
    data = api({"action": "query", "generator": "categorymembers", "gcmtitle": "Category:" + cat,
                "gcmtype": "file", "gcmlimit": 300, "prop": "imageinfo",
                "iiprop": "url|size|mime|extmetadata", "iiurlwidth": 1100, "format": "json"})
    return list(data.get("query", {}).get("pages", {}).values())


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--per", type=int, default=36)
    args = ap.parse_args()
    rows = []
    for kind, cats in CATEGORIES.items():
        out = CAND / kind
        out.mkdir(parents=True, exist_ok=True)
        kept, seen = 0, set()
        for cat in cats:
            for page in members(cat):
                if kept >= args.per:
                    break
                title = page.get("title", "")
                info = (page.get("imageinfo") or [{}])[0]
                w, h = info.get("width", 0), info.get("height", 0)
                if title in seen or info.get("mime") != "image/jpeg" or w < 900 or h < 600 or not 1.15 < w / h < 1.9:
                    continue
                if any(word in title.lower() for word in BAD):
                    continue
                seen.add(title)
                try:
                    raw = SESSION.get(info.get("thumburl") or info["url"], timeout=60).content
                    img = Image.open(io.BytesIO(raw)).convert("RGB")
                except Exception:
                    continue
                tilt, lines = tilt_degrees(img)
                if tilt > 1.2 or lines < 3:
                    continue
                img = ImageOps.fit(img, (720, 540), method=Image.LANCZOS)
                kept += 1
                name = "{}-{:03d}.jpg".format(kind, kept)
                img.save(out / name, "JPEG", quality=80, optimize=True, progressive=True)
                meta = info.get("extmetadata", {})
                rows.append({"name": kind + "/" + name, "kind": kind, "title": title,
                             "page": info.get("descriptionurl"), "tilt": round(tilt, 2),
                             "license": (meta.get("LicenseShortName") or {}).get("value", "Unknown"),
                             "artist": re.sub("<[^>]+>", "", (meta.get("Artist") or {}).get("value", "Unknown")).strip()})
                time.sleep(0.4)
            time.sleep(2)
        print(kind, kept, flush=True)
    (CAND / "candidates.json").write_text(json.dumps(rows, ensure_ascii=False, indent=2), encoding="utf-8")


if __name__ == "__main__":
    main()
