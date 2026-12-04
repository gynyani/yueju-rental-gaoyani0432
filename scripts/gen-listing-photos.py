# -*- coding: utf-8 -*-
"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-03
gen-listing-photos.py：用 SiliconFlow 文生图（Tongyi-MAI/Z-Image-Turbo）生成房源图。
- 封面：每套房一张，正视角、一点透视、竖线垂直；按户型区分客厅/卧室。
- 配套图：厨房、卫生间、洗衣机、冰箱、卧室五个图池，供详情页“配套实景”使用。
- 每张图做竖线倾斜检测（OpenCV Hough）与感知哈希去重，不合格自动重生成。
图片保留平台自带的“AI 生成”标识，credits.json 记录模型、提示词与种子。
用法：python scripts/gen-listing-photos.py --covers 925 --workers 8
"""
import argparse
import hashlib
import io
import json
import math
import random
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import cv2
import numpy as np
import requests
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
IMAGES = ROOT / "web" / "assets" / "images"
COVER_DIR = IMAGES / "listings"
DETAIL_DIR = IMAGES / "details"
MODEL = "Tongyi-MAI/Z-Image-Turbo"
API = "https://api.siliconflow.cn/v1/images/generations"

POOLS = {"kitchen": 120, "bath": 120, "bedroom": 130, "laundry": 100, "fridge": 100}

CAMERA = ("real estate listing photograph, camera held perfectly level at 1.4 m height, straight-on frontal view, "
          "one-point perspective, all vertical lines perfectly vertical and parallel, no tilt, no dutch angle, "
          "balanced composition, wide-angle lens without distortion, tidy and clean, photorealistic, sharp focus, "
          "high dynamic range, no people, no text")
NEGATIVE = ("tilted, dutch angle, skewed, rotated, crooked, fisheye, distorted perspective, low angle, high angle, "
            "blurry, people, person, text, logo, cluttered, dark, messy")

STYLES = [
    "Scandinavian style, light oak floor, white walls, light gray fabric",
    "modern minimalist style, warm gray tones, matte finishes",
    "Japanese style, natural ash wood, linen textiles, beige palette",
    "French cream style, soft beige walls, rounded furniture",
    "new Chinese style, walnut wood, a small ink painting on the wall",
    "contemporary style, terrazzo accents, sage green upholstery",
    "mid-century modern style, teak furniture, mustard yellow accents",
    "light luxury style, white wall panels, herringbone wood floor, brass details",
    "soft industrial style, black window frames, light concrete wall",
    "simply renovated Chinese apartment, light tiled floor, practical furniture",
    "warm wood style, rattan chairs, green potted plants",
    "coastal style, white and soft blue palette, linen curtains",
    "Muji style, pale wood, off-white walls, storage shelves",
    "modern style, dark walnut floor, white walls, caramel leather",
]
LIGHT = ["bright morning daylight", "soft afternoon sunlight through the window", "soft overcast daylight",
         "warm late afternoon light", "evening with warm ceiling lights and floor lamp on"]
VIEW = ["high-rise city view outside the window", "green trees outside the window",
        "residential buildings outside the window", "distant sea view outside the window", "blue sky outside"]
LIVING = [
    "compact living room of a one-bedroom apartment, sofa facing the TV wall, small coffee table",
    "living room with a three-seat sofa, coffee table, area rug and TV cabinet",
    "open living and dining room, sofa in front and dining table with four chairs in the background",
    "spacious living room with large floor-to-ceiling balcony window, L-shaped sofa",
]
LIVING_VIEW = ["camera facing the window wall", "camera facing the sofa wall", "camera facing the TV wall",
               "camera looking straight down the room toward the balcony"]
DETAIL_SUBJECT = {
    "kitchen": [
        "Chinese apartment kitchen, straight line layout cabinets, gas stove and range hood, sink under window",
        "Chinese apartment kitchen, U-shaped cabinets, gas stove, range hood, microwave, stainless sink",
        "Chinese apartment kitchen, L-shaped cabinets, built-in oven, gas stove, range hood",
        "small galley kitchen of an apartment, cabinets on both sides, gas stove, range hood",
        "open kitchen with breakfast bar facing the dining area, induction cooktop, range hood",
    ],
    "bath": [
        "apartment bathroom with glass shower partition for dry-wet separation, wall-hung toilet, vanity with mirror cabinet",
        "apartment bathroom, shower area with glass door, toilet, washbasin cabinet, electric water heater on the wall",
        "compact apartment bathroom, shower curtain, toilet, pedestal washbasin, mirror, towel rack",
        "apartment bathroom with bathtub and shower, toilet, double washbasin vanity",
    ],
    "laundry": [
        "front-load washing machine in a balcony laundry area, laundry cabinet above, clothes drying rack",
        "front-load washing machine built into a laundry cabinet with sink beside it",
        "top-load washing machine on an enclosed apartment balcony, utility sink, window",
        "washing machine and dryer stacked in a laundry nook, shelves with detergent",
        "front-load washing machine under the countertop in a bathroom niche",
    ],
    "fridge": [
        "double-door stainless refrigerator standing in an apartment kitchen, straight-on view of the refrigerator",
        "white side-by-side refrigerator beside kitchen cabinets, straight-on view",
        "french-door refrigerator in the dining area next to a sideboard, straight-on view",
        "compact single-door refrigerator beside a small dining table in a studio apartment, straight-on view",
        "built-in refrigerator flush with tall kitchen cabinets, straight-on view",
    ],
    "bedroom": [
        "apartment master bedroom with double bed, bedside tables, built-in wardrobe",
        "cozy apartment bedroom, double bed facing the camera, window with curtains, desk",
        "small apartment bedroom with neatly made single bed with duvet and pillows, wardrobe and study desk",
        "bedroom with bay window seat, double bed, bedside lamps",
    ],
}
COLORS = ["white", "wood grain", "sage green", "matte gray", "navy blue", "cream", "light gray", "dark green"]

lock = threading.Lock()
STOP = threading.Event()


class BalanceError(RuntimeError):
    pass


def load_key():
    for line in (ROOT / "server" / ".env").read_text(encoding="utf-8").splitlines():
        if line.startswith("SILICONFLOW_API_KEY="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("server/.env 缺少 SILICONFLOW_API_KEY")


KEY = load_key()
SESSION = requests.Session()


def cover_prompt(index, attempt):
    rnd = random.Random(index * 97 + attempt * 7919)
    kind = index % 5  # 与 GlobalDataSeeder.LAYOUTS 顺序一致：第 5 种为合租主卧
    style, light, view = rnd.choice(STYLES), rnd.choice(LIGHT), rnd.choice(VIEW)
    if kind == 4:
        subject = rnd.choice(DETAIL_SUBJECT["bedroom"])
        return "{}, {}, {}, {}, {}".format(subject, style, light, view, CAMERA)
    return "{}, {}, {}, {}, {}, {}".format(LIVING[kind], rnd.choice(LIVING_VIEW), style, light, view, CAMERA)


def detail_prompt(category, index, attempt):
    rnd = random.Random(hash(category) % 1000 + index * 131 + attempt * 7919)
    subject = rnd.choice(DETAIL_SUBJECT[category])
    style = rnd.choice(STYLES)
    color = rnd.choice(COLORS)
    return "{}, {} cabinets and accents, {}, {}, {}".format(subject, color, style, rnd.choice(LIGHT[:4]), CAMERA)


def tilt_degrees(img):
    """近竖直线段相对竖直方向的长度加权中位偏角；值越大越歪。"""
    gray = cv2.cvtColor(np.asarray(img), cv2.COLOR_RGB2GRAY)
    edges = cv2.Canny(gray, 60, 160)
    lines = cv2.HoughLinesP(edges, 1, np.pi / 360, 80, minLineLength=img.height // 6, maxLineGap=6)
    if lines is None:
        return 0.0, 0
    devs, weights = [], []
    for x1, y1, x2, y2 in np.asarray(lines).reshape(-1, 4):
        dx, dy = x2 - x1, y2 - y1
        angle = math.degrees(math.atan2(abs(dx), abs(dy)))
        if angle < 15:
            devs.append(angle)
            weights.append(math.hypot(dx, dy))
    if not devs:
        return 0.0, 0
    order = np.argsort(devs)
    cum = np.cumsum(np.array(weights)[order])
    return float(np.array(devs)[order][np.searchsorted(cum, cum[-1] / 2)]), len(devs)


def dhash(img):
    small = np.asarray(img.convert("L").resize((17, 16)), dtype=np.int16)
    bits = (small[:, 1:] > small[:, :-1]).flatten()
    return int("".join("1" if b else "0" for b in bits), 2)


def generate(prompt, seed):
    payload = {"model": MODEL, "prompt": prompt, "negative_prompt": NEGATIVE,
               "image_size": "1024x768", "batch_size": 1, "seed": seed}
    for attempt in range(6):
        if STOP.is_set():
            raise BalanceError("已停止：账户余额不足")
        try:
            r = SESSION.post(API, headers={"Authorization": "Bearer " + KEY}, json=payload, timeout=180)
            if r.status_code == 429:
                time.sleep(4 + attempt * 4)
                continue
            if r.status_code == 402 or '"code":30001' in r.text:
                STOP.set()
                raise BalanceError("SiliconFlow 余额不足（HTTP 402），充值后重新运行即可续跑")
            r.raise_for_status()
            url = r.json()["images"][0]["url"]
            data = SESSION.get(url, timeout=90).content
            return Image.open(io.BytesIO(data)).convert("RGB")
        except BalanceError:
            raise
        except Exception as exc:  # 网络抖动重试
            if attempt == 5:
                raise
            time.sleep(2 + attempt * 3)
    raise RuntimeError("rate limited")


def job(task, hashes, max_tilt):
    kind, index, path, size = task
    best = None
    for attempt in range(4):
        prompt = cover_prompt(index, attempt) if kind == "cover" else detail_prompt(kind, index, attempt)
        seed = int(hashlib.md5("{}-{}-{}".format(kind, index, attempt).encode()).hexdigest()[:8], 16) % 2_000_000_000
        img = generate(prompt, seed)
        tilt, n = tilt_degrees(img)
        h = dhash(img)
        with lock:
            dup = any(bin(h ^ other).count("1") <= 8 for other in hashes.get(kind, []))
        if best is None or tilt < best[1]:
            best = (img, tilt, prompt, seed, h)
        if tilt <= max_tilt and not dup:
            break
    img, tilt, prompt, seed, h = best
    with lock:
        hashes.setdefault(kind, []).append(h)
    out = img.resize(size, Image.LANCZOS)
    path.parent.mkdir(parents=True, exist_ok=True)
    out.save(path, "JPEG", quality=82, optimize=True, progressive=True)
    raw = path.read_bytes()
    return {"name": path.relative_to(IMAGES).as_posix(), "kind": kind, "model": MODEL, "seed": seed,
            "prompt": prompt, "tilt": round(tilt, 2), "attempts": attempt + 1,
            "license": "AI 生成（SiliconFlow / Z-Image-Turbo），课程演示用",
            "hash": hashlib.sha256(raw).hexdigest(), "bytes": len(raw)}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--covers", type=int, default=925)
    ap.add_argument("--workers", type=int, default=8)
    ap.add_argument("--max-tilt", type=float, default=1.0)
    ap.add_argument("--only", default="")
    args = ap.parse_args()

    tasks = []
    if not args.only or args.only == "cover":
        for i in range(args.covers):
            tasks.append(("cover", i, COVER_DIR / "cover-{:04d}.jpg".format(i + 1), (800, 600)))
    for cat, n in POOLS.items():
        if args.only and args.only != cat:
            continue
        for i in range(n):
            tasks.append((cat, i, DETAIL_DIR / cat / "{}-{:03d}.jpg".format(cat, i + 1), (720, 540)))

    log_path = ROOT / "scripts" / "_audit" / "gen-log.jsonl"
    done = {}
    if log_path.exists():
        for line in log_path.read_text(encoding="utf-8").splitlines():
            row = json.loads(line)
            done[row["name"]] = row
    todo = [t for t in tasks if t[2].relative_to(IMAGES).as_posix() not in done or not t[2].exists()]
    print("total={} done={} todo={}".format(len(tasks), len(done), len(todo)), flush=True)
    hashes = {}
    begin = time.time()
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = {pool.submit(job, t, hashes, args.max_tilt): t for t in todo}
        for k, fut in enumerate(as_completed(futures), start=1):
            task = futures[fut]
            try:
                row = fut.result()
            except Exception as exc:
                print("FAIL", task[0], task[1], exc, flush=True)
                continue
            with lock, log_path.open("a", encoding="utf-8") as fh:
                fh.write(json.dumps(row, ensure_ascii=False) + "\n")
            if k % 25 == 0:
                print("progress={}/{} {:.0f}s".format(k, len(todo), time.time() - begin), flush=True)
    print("done", flush=True)


if __name__ == "__main__":
    main()
