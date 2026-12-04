"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
audit-images.py：用 Qwen3-VL 逐张判断图片能否作为现代住宅房源展示图。
结果写入 scripts/_audit/vision-audit.jsonl，可断点续跑。
"""
import base64
import io
import json
import os
import re
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import requests
from PIL import Image

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web" / "assets" / "images"
OUT = ROOT / "scripts" / "_audit" / "vision-audit.jsonl"
OUT.parent.mkdir(parents=True, exist_ok=True)

PROMPT = (
    "判断这张图能否作为现代住宅整租公寓的房源展示图。只输出一个 JSON："
    '{"ok":true或false,"type":"卧室/客厅/厨房/餐厅/卫生间/书房/阳台/其他","reason":"不超过30字"}。'
    "只允许现代住宅室内实拍。排除：教堂、宫殿、城堡、博物馆、酒店、办公室、餐厅、商店、建筑外观、"
    "历史展陈、绘画版画、食物特写、人物特写、纯纹理、楼梯间、地下室、废墟、工地。"
    "老旧的普通住宅卧室/客厅/厨房只要干净、确实是居住空间，可以算通过；不要因为装修旧就排除。"
)


def load_key():
    env = {}
    for line in (ROOT / "server" / ".env").read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.strip().startswith("#"):
            key, value = line.split("=", 1)
            env[key.strip()] = value.strip()
    return env["SILICONFLOW_API_KEY"]


KEY = load_key()
URL = "https://api.siliconflow.cn/v1/chat/completions"
MODEL = "Qwen/Qwen3-VL-32B-Instruct"


def data_uri(path):
    with Image.open(path) as img:
        img = img.convert("RGB")
        img.thumbnail((1000, 1000))
        buffer = io.BytesIO()
        img.save(buffer, format="JPEG", quality=86)
    return "data:image/jpeg;base64," + base64.b64encode(buffer.getvalue()).decode()


def classify(path):
    payload = {
        "model": MODEL,
        "messages": [{
            "role": "user",
            "content": [
                {"type": "image_url", "image_url": {"url": data_uri(path)}},
                {"type": "text", "text": PROMPT},
            ],
        }],
        "max_tokens": 90,
        "temperature": 0,
    }
    for attempt in range(4):
        try:
            response = requests.post(
                URL,
                headers={"Authorization": "Bearer " + KEY, "Content-Type": "application/json"},
                json=payload,
                timeout=120,
            )
            if response.status_code == 429:
                time.sleep(2 + attempt * 2)
                continue
            response.raise_for_status()
            text = response.json()["choices"][0]["message"]["content"].strip()
            match = re.search(r"\{[\s\S]*\}", text)
            parsed = json.loads(match.group(0)) if match else {"ok": False, "type": "其他", "reason": text[:60]}
            return parsed
        except Exception as error:
            if attempt == 3:
                return {"ok": False, "type": "error", "reason": str(error)[:80]}
            time.sleep(1 + attempt * 2)


def main():
    files = sorted((WEB / "rooms").glob("room-*.jpg")) + sorted((WEB / "rooms2").glob("cat-*.jpg"))
    done = {}
    if OUT.exists():
        for line in OUT.read_text(encoding="utf-8").splitlines():
            try:
                row = json.loads(line)
                done[row["path"]] = row
            except Exception:
                pass
    todo = [path for path in files if str(path) not in done]
    print(f"total={len(files)} done={len(done)} todo={len(todo)}", flush=True)
    with ThreadPoolExecutor(max_workers=4) as pool:
        futures = {pool.submit(classify, path): path for path in todo}
        for index, future in enumerate(as_completed(futures), start=1):
            path = futures[future]
            result = future.result()
            row = {"path": str(path), "ok": bool(result.get("ok")), "type": result.get("type", "其他"),
                   "reason": result.get("reason", ""), "model": MODEL}
            with OUT.open("a", encoding="utf-8") as handle:
                handle.write(json.dumps(row, ensure_ascii=False) + "\n")
            if index % 20 == 0:
                print(f"progress={index}/{len(todo)}", flush=True)
    print("done", flush=True)


if __name__ == "__main__":
    main()
