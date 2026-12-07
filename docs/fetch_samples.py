# -*- coding: utf-8 -*-
"""抓取真实接口响应，供 interface.md 引用（截断到合适长度）。"""
import json
import sys
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")
API = "http://localhost:8080/api"
OUT = r"E:\hight  page\大作业\docs\samples.json"


def call(path, method="GET", body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(API + path, data=data, method=method,
                                 headers={"Content-Type": "application/json",
                                          **({"Authorization": "Bearer " + token} if token else {})})
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.loads(r.read())


def trim(obj, depth=0):
    if isinstance(obj, dict):
        return {k: trim(v, depth + 1) for k, v in list(obj.items())[:14]}
    if isinstance(obj, list):
        return [trim(x, depth + 1) for x in obj[:2]]
    if isinstance(obj, str) and len(obj) > 120:
        return obj[:120] + "…"
    return obj


tenant = call("/auth/login", "POST", {"username": "zhangsan", "password": "123456", "role": "tenant"})["data"]
admin = call("/auth/login", "POST", {"username": "admin", "password": "123456", "role": "admin"})["data"]

targets = [
    ("health", "/health", "GET", None, None),
    ("home", "/portal/home", "GET", None, None),
    ("cities", "/portal/cities", "GET", None, None),
    ("city", "/portal/cities/dalian", "GET", None, None),
    ("houses", "/portal/houses?city=dalian&page=1&size=2", "GET", None, None),
    ("house", "/portal/houses/1261", "GET", None, None),
    ("comments", "/portal/houses/1261/comments", "GET", None, None),
    ("meta", "/portal/meta", "GET", None, None),
    ("banners", "/portal/banners?city=dalian", "GET", None, None),
    ("communities", "/portal/communities?city=dalian&size=1", "GET", None, None),
    ("agents", "/portal/agents?city=dalian&size=1", "GET", None, None),
    ("articles", "/portal/articles?city=dalian&size=1", "GET", None, None),
    ("market", "/portal/market?city=dalian", "GET", None, None),
    ("compare", "/portal/compare?ids=1261,1260", "GET", None, None),
    ("captcha", "/auth/captcha", "GET", None, None),
    ("me", "/auth/me", "GET", None, tenant["token"]),
    ("overview", "/users/overview", "GET", None, tenant["token"]),
    ("favorites", "/favorites", "GET", None, tenant["token"]),
    ("myViewings", "/viewings/my", "GET", None, tenant["token"]),
    ("myOrders", "/orders/my", "GET", None, tenant["token"]),
    ("adminOverview", "/admin/overview", "GET", None, admin["token"]),
    ("adminHouses", "/admin/houses?page=1&size=1", "GET", None, admin["token"]),
    ("adminUsers", "/admin/users", "GET", None, admin["token"]),
    ("adminBanners", "/admin/banners", "GET", None, admin["token"]),
    ("adminAiRuns", "/admin/ai-runs?size=1", "GET", None, admin["token"]),
    ("aiInfo", "/ai/info", "GET", None, None),
]

result = {}
for name, path, method, body, token in targets:
    try:
        result[name] = trim(call(path, method, body, token))
    except Exception as exc:  # noqa: BLE001
        result[name] = {"error": str(exc)[:120]}

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(result, f, ensure_ascii=False, indent=2)
print("written", OUT)
for k, v in result.items():
    flag = "ERR" if isinstance(v, dict) and "error" in v else "ok"
    print(f"{flag:3} {k}")