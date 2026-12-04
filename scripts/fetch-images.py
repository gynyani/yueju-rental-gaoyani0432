# -*- coding: utf-8 -*-
"""
悦居房源与城市图片采集（课程素材本地化）
- 仅从 Wikimedia Commons 下载可公开使用的图片；
- 房间图裁成 720x480，城市图裁成 960x600，全部保存到 web/assets/images；
- 生成 credits.json，保留作者、许可与原始页面，便于报告引用。
用法：
  python scripts/fetch-images.py --count
  python scripts/fetch-images.py --rooms 760 --cities 2
"""
import argparse
import concurrent.futures
import hashlib
import io
import json
import os
import re
import time
from pathlib import Path

import requests
from PIL import Image, ImageOps

API = "https://commons.wikimedia.org/w/api.php"
UA = "YuejuCourseProject/1.0 (educational; contact: course project)"
ROOT = Path(__file__).resolve().parent.parent
ROOMS_DIR = ROOT / "web" / "assets" / "images" / "rooms"
CITY_DIR = ROOT / "web" / "assets" / "images" / "cities"

ROOM_QUERIES = [
    "apartment interior",
    "apartment bedroom",
    "apartment living room",
    "studio apartment interior",
    "modern apartment interior",
    "small apartment interior",
    "rental apartment interior",
    "furnished apartment interior",
    "flat interior",
    "living room interior",
    "bedroom interior",
    "apartment kitchen",
    "dining room apartment",
    "apartment room interior",
]
BAD_WORDS = [
    "floor plan", "floorplan", "plan", "map", "diagram", "logo", "drawing", "sketch",
    "exterior", "facade", "building", "construction", "street", "museum", "office",
    "store", "church", "school", "hospital", "restaurant", "hotel exterior",
    "render", "3d", "model", "empty lot", "ruin",
]

CITIES = [
    ("dalian", "大连"), ("beijing", "北京"), ("shanghai", "上海"), ("guangzhou", "广州"),
    ("shenzhen", "深圳"), ("hangzhou", "杭州"), ("nanjing", "南京"), ("suzhou", "苏州"),
    ("chengdu", "成都"), ("chongqing", "重庆"), ("wuhan", "武汉"), ("xian", "西安"),
    ("tianjin", "天津"), ("qingdao", "青岛"), ("shenyang", "沈阳"), ("changsha", "长沙"),
    ("zhengzhou", "郑州"), ("xiamen", "厦门"), ("kunming", "昆明"), ("haerbin", "哈尔滨"),
    ("changchun", "长春"), ("jinan", "济南"), ("hefei", "合肥"), ("fuzhou", "福州"),
    ("nanchang", "南昌"), ("nanning", "南宁"), ("guiyang", "贵阳"), ("taiyuan", "太原"),
    ("shijiazhuang", "石家庄"), ("lanzhou", "兰州"), ("wulumuqi", "乌鲁木齐"),
    ("huhehaote", "呼和浩特"), ("haikou", "海口"), ("lhasa", "拉萨"),
    ("xining", "西宁"), ("yinchuan", "银川"),
]

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": UA})


def api(params):
    for attempt in range(4):
        try:
            response = SESSION.get(API, params=params, timeout=40)
            if response.status_code == 429:
                time.sleep(4 + attempt * 3)
                continue
            response.raise_for_status()
            return response.json()
        except Exception as exc:
            if attempt == 3:
                print("API失败", params.get("gsrsearch"), exc)
                return {}
            time.sleep(2 + attempt * 2)
    return {}


def search_files(term, pages=4):
    found = []
    offset = 0
    for _ in range(pages):
        data = api({
            "action": "query", "generator": "search", "gsrsearch": term,
            "gsrnamespace": 6, "gsrlimit": 50, "gsroffset": offset,
            "prop": "imageinfo", "iiprop": "url|size|mime|extmetadata",
            "iiurlwidth": 1100, "format": "json",
        })
        rows = data.get("query", {}).get("pages", {})
        found.extend(rows.values())
        if "continue" not in data:
            break
        offset = data["continue"].get("gsroffset", offset + 50)
        time.sleep(1.0)
    time.sleep(1.2)
    return found


def acceptable(page):
    title = page.get("title", "").lower()
    info = (page.get("imageinfo") or [{}])[0]
    width, height = info.get("width", 0), info.get("height", 0)
    mime = info.get("mime", "")
    if mime not in ("image/jpeg", "image/png") or width < 900 or height < 600:
        return False
    if width / max(height, 1) < 1.15 or width / max(height, 1) > 2.1:
        return False
    if any(word in title for word in BAD_WORDS):
        return False
    return True


def candidate_list(queries, minimum=760):
    seen_titles = set()
    candidates = []
    for term in queries:
        for page in search_files(term):
            title = page.get("title", "")
            if title in seen_titles or not acceptable(page):
                continue
            seen_titles.add(title)
            info = page["imageinfo"][0]
            meta = info.get("extmetadata", {})
            candidates.append({
                "title": title,
                "url": info.get("thumburl") or info.get("url"),
                "page": info.get("descriptionurl"),
                "license": (meta.get("LicenseShortName", {}) or {}).get("value", "Unknown"),
                "artist": re.sub("<[^>]+>", "", (meta.get("Artist", {}) or {}).get("value", "Unknown")),
            })
        print(f"候选 {term}: 累计 {len(candidates)}")
        if len(candidates) >= minimum + 200:
            break
    return candidates


def fetch_bytes(item):
    for attempt in range(3):
        try:
            response = SESSION.get(item["url"], timeout=60)
            response.raise_for_status()
            return item, response.content
        except Exception:
            time.sleep(1 + attempt)
    return item, None


def save_room(item, index):
    item, payload = fetch_bytes(item)
    if not payload:
        return None
    try:
        image = Image.open(io.BytesIO(payload)).convert("RGB")
        image = ImageOps.fit(image, (720, 480), method=Image.Resampling.LANCZOS, centering=(0.5, 0.5))
        output = io.BytesIO()
        image.save(output, "JPEG", quality=56, optimize=True, progressive=True)
        data = output.getvalue()
        digest = hashlib.sha256(data).hexdigest()
        name = f"room-{index:03d}.jpg"
        path = ROOMS_DIR / name
        if path.exists():
            old = hashlib.sha256(path.read_bytes()).hexdigest()
            if old == digest:
                return {"name": name, "hash": digest, "title": item["title"], "page": item["page"],
                        "license": item["license"], "artist": item["artist"], "bytes": len(data)}
        path.write_bytes(data)
        return {"name": name, "hash": digest, "title": item["title"], "page": item["page"],
                "license": item["license"], "artist": item["artist"], "bytes": len(data)}
    except Exception as exc:
        print("处理失败", item["title"], exc)
        return None


def city_candidate(city_name):
    terms = [f"{city_name} skyline", f"{city_name} city view", f"{city_name} aerial"]
    for term in terms:
        pages = search_files(term, pages=1)
        for page in pages:
            info = (page.get("imageinfo") or [{}])[0]
            if info.get("mime") != "image/jpeg" or info.get("width", 0) < 900:
                continue
            title = page.get("title", "").lower()
            if any(w in title for w in ["map", "logo", "plan", "diagram", "flag", "coat of arms"]):
                continue
            meta = info.get("extmetadata", {})
            return {
                "title": page.get("title"), "url": info.get("thumburl") or info.get("url"),
                "page": info.get("descriptionurl"),
                "license": (meta.get("LicenseShortName", {}) or {}).get("value", "Unknown"),
                "artist": re.sub("<[^>]+>", "", (meta.get("Artist", {}) or {}).get("value", "Unknown")),
            }
    return None


def save_city(city_code, city_name, slot, item):
    item, payload = fetch_bytes(item)
    if not payload:
        return None
    try:
        image = Image.open(io.BytesIO(payload)).convert("RGB")
        image = ImageOps.fit(image, (960, 600), method=Image.Resampling.LANCZOS, centering=(0.5, 0.45))
        name = f"{city_code}-{slot}.jpg"
        path = CITY_DIR / name
        image.save(path, "JPEG", quality=58, optimize=True, progressive=True)
        return {"name": name, "title": item["title"], "page": item["page"], "license": item["license"],
                "artist": item["artist"], "bytes": path.stat().st_size}
    except Exception as exc:
        print("城市图处理失败", city_name, exc)
        return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--count", action="store_true")
    parser.add_argument("--rooms", type=int, default=760)
    parser.add_argument("--cities", type=int, default=2)
    args = parser.parse_args()
    ROOMS_DIR.mkdir(parents=True, exist_ok=True)
    CITY_DIR.mkdir(parents=True, exist_ok=True)

    candidates = candidate_list(ROOM_QUERIES, args.rooms)
    print("合格候选", len(candidates))
    if args.count:
        return
    if len(candidates) < args.rooms:
        print(f"候选不足：{len(candidates)} < {args.rooms}，将使用全部候选")
        args.rooms = len(candidates)

    results = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        futures = [pool.submit(save_room, item, i + 1) for i, item in enumerate(candidates[:args.rooms])]
        for future in concurrent.futures.as_completed(futures):
            result = future.result()
            if result:
                results.append(result)
    results.sort(key=lambda row: row["name"])
    hashes = set()
    unique = []
    for row in results:
        if row["hash"] in hashes:
            continue
        hashes.add(row["hash"])
        unique.append(row)
    print("房间图落地", len(unique), "总字节", sum(x["bytes"] for x in unique))
    (ROOMS_DIR / "credits.json").write_text(json.dumps(unique, ensure_ascii=False, indent=2), encoding="utf-8")

    city_rows = []
    jobs = []
    for code, name in CITIES:
        for slot in range(1, args.cities + 1):
            jobs.append((code, name, slot))
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        futures = []
        for code, name, slot in jobs:
            item = city_candidate(name)
            if item:
                futures.append((code, name, slot, pool.submit(save_city, code, name, slot, item)))
        for code, name, slot, future in futures:
            row = future.result()
            if row:
                row["city"] = code
                city_rows.append(row)
    (CITY_DIR / "credits.json").write_text(json.dumps(city_rows, ensure_ascii=False, indent=2), encoding="utf-8")
    print("城市图落地", len(city_rows), "总字节", sum(x["bytes"] for x in city_rows))


if __name__ == "__main__":
    main()
