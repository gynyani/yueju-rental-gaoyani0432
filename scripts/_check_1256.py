# -*- coding: utf-8 -*-
"""确认 id=1256 这条房源在接口里能不能查到：后台列表 + 详情 + 前台搜索"""
import base64
import json
import re
import sys
import urllib.error
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")
BASE = "http://localhost:8080/api"


def call(path, method="GET", body=None, token=None):
    req = urllib.request.Request(BASE + path, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    data = json.dumps(body, ensure_ascii=False).encode("utf-8") if body is not None else None
    try:
        with urllib.request.urlopen(req, data, timeout=20) as r:
            return r.status, json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"raw": raw}


s, j = call("/auth/captcha")
cid = j["data"]["captchaId"]
svg = base64.b64decode(j["data"]["image"].split(",", 1)[1]).decode("utf-8")
code = "".join(re.findall(r">([A-Z0-9])</text>", svg))
s, j = call("/auth/login", "POST", {"username": "admin", "password": "123456", "role": "admin",
                                    "captchaId": cid, "captchaCode": code})
token = j["data"]["token"]

print("=== 后台列表：关键词 东港印象 ===")
s, j = call("/admin/houses?page=1&size=10&keyword=" + urllib.request.quote("东港印象"), "GET", None, token)
rows = (j.get("data") or {}).get("list") or (j.get("data") or {}).get("records") or []
print("HTTP", s, "命中", len(rows), "条")
for r in rows:
    print("   id=%s  %s  status=%s" % (r.get("id"), r.get("title"), r.get("status")))

print("\n=== 后台详情：/admin/houses/1256 ===")
s, j = call("/admin/houses/1256", "GET", None, token)
d = j.get("data") or {}
h = d.get("house") or d
print("HTTP", s, "id=", h.get("id"), "title=", h.get("title"), "status=", h.get("status"))

print("\n=== 前台搜索：/portal/houses?keyword=东港印象 ===")
s, j = call("/portal/houses?page=1&size=10&keyword=" + urllib.request.quote("东港印象"))
data = j.get("data") or {}
lst = data.get("list") or data.get("records") or []
print("HTTP", s, "命中", len(lst), "条, total=", data.get("total"))
for r in lst:
    print("   id=%s  %s" % (r.get("id"), r.get("title")))