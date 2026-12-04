# -*- coding: utf-8 -*-
"""从 Wikimedia Commons 的室内分类中下载精选房源图，作为房间图库补充。
分类比关键词搜索更干净：Living rooms / Bedrooms / Kitchens / Interiors of houses。
"""
import argparse
import concurrent.futures
import hashlib
import io
import json
import re
import time
from pathlib import Path

import requests
from PIL import Image, ImageOps

API = "https://commons.wikimedia.org/w/api.php"
UA = "YuejuCourseProject/1.0 (educational)"
ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "web" / "assets" / "images" / "rooms2"
CATEGORIES = ["Living rooms", "Bedrooms", "Kitchens", "Dining rooms", "Interiors of houses", "Rooms"]
BAD = ["church", "cathedral", "chapel", "palace", "castle", "museum", "hotel", "office", "restaurant",
       "bar ", "store", "shop", "hospital", "school", "library", "factory", "warehouse", "grave",
       "exterior", "facade", "building", "plan", "map", "diagram", "drawing", "sketch", "painting",
       "engraving", "poster", "logo", "sign", "monaster", "temple", "abbey", "mansion", "hall of",
       "victorian", "medieval", "18th", "19th", "historic", "stately", "lobby", "atrium"]

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": UA})


def api(params):
    for attempt in range(4):
        try:
            r = SESSION.get(API, params=params, timeout=40)
            if r.status_code == 429:
                time.sleep(5 + attempt * 4)
                continue
            r.raise_for_status()
            return r.json()
        except Exception as exc:
            if attempt == 3:
                print("API失败", params.get("gcmtitle"), exc)
                return {}
            time.sleep(2 + attempt * 2)
    return {}


def category_files(cat):
    data = api({
        "action": "query", "generator": "categorymembers", "gcmtitle": "Category:" + cat,
        "gcmtype": "file", "gcmlimit": 500, "prop": "imageinfo",
        "iiprop": "url|size|mime|extmetadata", "iiurlwidth": 1100, "format": "json",
    })
    return list(data.get("query", {}).get("pages", {}).values())


def ok(page):
    title = page.get("title", "").lower()
    info = (page.get("imageinfo") or [{}])[0]
    if info.get("mime") not in ("image/jpeg", "image/png"):
        return False
    w, h = info.get("width", 0), info.get("height", 0)
    if w < 900 or h < 600 or w / max(h, 1) < 1.2 or w / max(h, 1) > 2.1:
        return False
    return not any(word in title for word in BAD)


def fetch(item):
    for attempt in range(3):
        try:
            r = SESSION.get(item["url"], timeout=60)
            r.raise_for_status()
            return item, r.content
        except Exception:
            time.sleep(1 + attempt)
    return item, None


def save(item, index):
    item, payload = fetch(item)
    if not payload:
        return None
    try:
        image = Image.open(io.BytesIO(payload)).convert("RGB")
        image = ImageOps.fit(image, (720, 480), method=Image.Resampling.LANCZOS, centering=(0.5, 0.5))
        out = io.BytesIO()
        image.save(out, "JPEG", quality=56, optimize=True, progressive=True)
        data = out.getvalue()
        digest = hashlib.sha256(data).hexdigest()
        name = f"cat-{index:03d}.jpg"
        (OUT / name).write_bytes(data)
        return {"name": name, "hash": digest, "title": item["title"], "page": item["page"],
                "license": item["license"], "artist": item["artist"], "bytes": len(data), "category": item["category"]}
    except Exception as exc:
        print("处理失败", item["title"], exc)
        return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--count", type=int, default=600)
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    seen = set()
    candidates = []
    for cat in CATEGORIES:
        pages = category_files(cat)
        print(cat, len(pages))
        for page in pages:
            title = page.get("title", "")
            if title in seen or not ok(page):
                continue
            seen.add(title)
            info = page["imageinfo"][0]
            meta = info.get("extmetadata", {})
            candidates.append({
                "title": title, "url": info.get("thumburl") or info.get("url"),
                "page": info.get("descriptionurl"),
                "license": (meta.get("LicenseShortName", {}) or {}).get("value", "Unknown"),
                "artist": re.sub("<[^>]+>", "", (meta.get("Artist", {}) or {}).get("value", "Unknown")),
                "category": cat,
            })
        time.sleep(3)
    print("候选", len(candidates))
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        futures = [pool.submit(save, item, i + 1) for i, item in enumerate(candidates[:args.count])]
        results = [f.result() for f in concurrent.futures.as_completed(futures)]
    results = [r for r in results if r]
    results.sort(key=lambda x: x["name"])
    hashes = set()
    unique = []
    for row in results:
        if row["hash"] not in hashes:
            hashes.add(row["hash"])
            unique.append(row)
    (OUT / "credits.json").write_text(json.dumps(unique, ensure_ascii=False, indent=2), encoding="utf-8")
    print("落地", len(unique), "字节", sum(x["bytes"] for x in unique))


if __name__ == "__main__":
    main()
