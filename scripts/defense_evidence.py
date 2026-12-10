# -*- coding: utf-8 -*-
"""答辩用真实请求取证：JWT 登录/携带/拒绝 + 列表筛选分页 + Redis 缓存统计"""
import json
import urllib.request
import urllib.error

BASE = "http://localhost:8080/api"


def call(method, path, body=None, token=None):
    url = BASE + path
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req) as r:
            return r.status, json.loads(r.read().decode())
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode())


print("=== 1. 登录拿 Token（租客 zhangsan） ===")
st, res = call("POST", "/auth/login", {"username": "zhangsan", "password": "123456"})
tok = res["data"]["token"]
print("HTTP", st, "| code", res["code"], "| role", res["data"].get("role"))
print("token 前 60 位:", tok[:60] + "...")
print("token 段数:", len(tok.split(".")), "段（header.payload.signature）")
print("token 长度:", len(tok))

print()
print("=== 2. 不带 Token 访问业务接口 GET /api/favorites ===")
st, res = call("GET", "/favorites")
print("HTTP", st, "| code", res["code"], "| message", res["message"])

print()
print("=== 3. 带 Token 访问同一接口 ===")
st, res = call("GET", "/favorites", token=tok)
print("HTTP", st, "| code", res["code"], "| message", res["message"], "| 收藏条数", len(res["data"]))
if res["data"]:
    h = res["data"][0]
    print("第一条收藏:", h["id"], h["title"])

print()
print("=== 4. 管理员登录 + 缓存统计（Redis 是否可用 / 命中率） ===")
st, res = call("POST", "/auth/login", {"username": "admin", "password": "123456", "role": "admin"})
atok = res["data"]["token"]
print("admin 登录 HTTP", st, "| role", res["data"].get("role"))
st, res = call("GET", "/admin/cache/stats", token=atok)
print("HTTP", st, "| data:", json.dumps(res["data"], ensure_ascii=False))

print()
print("=== 5. 房源列表：多条件筛选 + 排序 + 分页 ===")
q1 = "/portal/houses?city=dalian&roomCount=2&minRent=2000&maxRent=4000&sort=price_asc&pageNum=1&pageSize=5"
q2 = "/portal/houses?city=dalian&roomCount=2&minRent=2000&maxRent=4000&sort=price_asc&pageNum=2&pageSize=5"
for tag, q in (("第 1 页", q1), ("第 2 页", q2)):
    st, res = call("GET", q)
    d = res["data"]
    print(tag, "HTTP", st, "| total", d["total"], "| pageNum", d["pageNum"],
          "| pageSize", d["pageSize"], "| 本页条数", len(d["list"]))
    for h in d["list"][:3]:
        print("   ", h["id"], h["monthlyRent"], "元", h["title"][:28])

print()
print("=== 6. 不存在的 ID 删除（不存在时的返回） ===")
st, res = call("DELETE", "/admin/houses/99999999", token=atok)
print("HTTP", st, "| code", res["code"], "| message", res["message"])