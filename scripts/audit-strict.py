"""
姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
audit-strict.py：对 146 张初筛通过的图片做第二轮严格审核，剔除餐饮、人物、酒店、历史展陈。
"""
import base64
import io
import json
import re
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import requests
from PIL import Image

ROOT = Path(r"E:\hight  page\大作业")
LISTINGS = ROOT / "web" / "assets" / "images" / "listings"
OUT = ROOT / "scripts" / "_audit" / "vision-audit-strict.jsonl"

PROMPT = (
    "这是租房平台的房源封面。只有同时满足以下条件才输出 ok=true："
    "1) 画面是室内照片；2) 是普通住宅的卧室、客厅、厨房、卫生间、书房、餐厅或阳台；"
    "3) 不是酒店客房/酒店大堂、博物馆、宫殿、教堂、办公室、餐厅后厨、餐馆、商店、工地、废墟、地下室、楼梯、建筑外观；"
    "4) 画面中没有人物正脸或人物特写；5) 不是绘画、版画、食物特写、纯纹理。"
    "普通老小区的旧装修可以通过，但历史宫殿式陈设、展陈式房间不通过。"
    '只输出 JSON：{"ok":true或false,"type":"卧室/客厅/厨房/卫生间/书房/餐厅/阳台/其他","reason":"不超过25字"}'
)

env = {}
for line in (ROOT / "server" / ".env").read_text(encoding="utf-8").splitlines():
    if "=" in line and not line.strip().startswith("#"):
        key, value = line.split("=", 1)
        env[key.strip()] = value.strip()
KEY = env["SILICONFLOW_API_KEY"]


def data_uri(path):
    with Image.open(path) as img:
        img = img.convert("RGB")
        img.thumbnail((900, 900))
        buffer = io.BytesIO()
        img.save(buffer, format="JPEG", quality=84)
    return "data:image/jpeg;base64," + base64.b64encode(buffer.getvalue()).decode()


def classify(path):
    payload = {
        "model": "Qwen/Qwen3-Omni-30B-A3B-Instruct",
        "messages": [{"role": "user", "content": [
            {"type": "image_url", "image_url": {"url": data_uri(path)}},
            {"type": "text", "text": PROMPT},
        ]}],
        "max_tokens": 90,
        "temperature": 0,
    }
    for attempt in range(4):
        try:
            response = requests.post(
                "https://api.siliconflow.cn/v1/chat/completions",
                headers={"Authorization": "Bearer " + KEY, "Content-Type": "application/json"},
                json=payload, timeout=120,
            )
            if response.status_code == 429:
                time.sleep(2 + attempt * 2)
                continue
            response.raise_for_status()
            text = response.json()["choices"][0]["message"]["content"].strip()
            match = re.search(r"\{[\s\S]*\}", text)
            return json.loads(match.group(0)) if match else {"ok": False, "type": "其他", "reason": text[:60]}
        except Exception as error:
            if attempt == 3:
                return {"ok": False, "type": "error", "reason": str(error)[:70]}
            time.sleep(1 + attempt * 2)


def main():
    files = sorted(LISTINGS.glob("listing-*.jpg"))
    done = {}
    if OUT.exists():
        for line in OUT.read_text(encoding="utf-8").splitlines():
            row = json.loads(line)
            done[row["path"]] = row
    todo = [f for f in files if str(f) not in done]
    print(f"total={len(files)} done={len(done)} todo={len(todo)}", flush=True)
    with ThreadPoolExecutor(max_workers=4) as pool:
        futures = {pool.submit(classify, f): f for f in todo}
        for index, future in enumerate(as_completed(futures), start=1):
            path = futures[future]
            result = future.result()
            with OUT.open("a", encoding="utf-8") as handle:
                handle.write(json.dumps({"path": str(path), "ok": bool(result.get("ok")),
                                         "type": result.get("type", "其他"),
                                         "reason": result.get("reason", "")}, ensure_ascii=False) + "\n")
            if index % 20 == 0:
                print(f"progress={index}/{len(todo)}", flush=True)
    print("done", flush=True)


if __name__ == "__main__":
    main()
