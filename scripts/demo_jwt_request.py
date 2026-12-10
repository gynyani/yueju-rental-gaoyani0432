# -*- coding: utf-8 -*-
"""
答辩第 26 题（JWT 身份认证）现场演示：登录拿 Token -> 不带 Token 请求 -> 带 Token 请求
把"实际请求"的请求行、请求头、响应码、响应体原样打印出来，可直接对着屏幕念
"""
import base64
import json
import re
import sys
import urllib.error
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")
BASE = "http://localhost:8080/api"


def send(path, method="GET", body=None, token=None, title=""):
    req = urllib.request.Request(BASE + path, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    data = json.dumps(body, ensure_ascii=False).encode("utf-8") if body is not None else None
    print("\n----- %s -----" % title)
    print("请求行： %s %s" % (method, "/api" + path))
    print("请求头： Content-Type: application/json")
    if token:
        print("请求头： Authorization: Bearer " + token[:24] + "..." + token[-8:])
    else:
        print("请求头： （没有 Authorization）")
    try:
        with urllib.request.urlopen(req, data, timeout=20) as r:
            code, raw = r.status, r.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        code, raw = e.code, e.read().decode("utf-8")
    try:
        j = json.loads(raw)
        body_txt = json.dumps({k: (v if k != "data" else (("数组 %d 条" % len(v)) if isinstance(v, list) else v))
                               for k, v in j.items()}, ensure_ascii=False)
    except Exception:
        body_txt = raw[:300]
    print("响应码： HTTP", code)
    print("响应体：", body_txt)
    return code, raw


print("========== 第一步：没登录，先直接访问业务接口 ==========")
send("/favorites", "GET", None, None, "未携带 Token 访问我的收藏")

print("\n========== 第二步：登录，换取 Token ==========")
s, j0 = send("/auth/captcha", "GET", None, None, "获取验证码")
cid = json.loads(j0)["data"]["captchaId"]
svg = base64.b64decode(json.loads(j0)["data"]["image"].split(",", 1)[1]).decode("utf-8")
code = "".join(re.findall(r">([A-Z0-9])</text>", svg))
req = urllib.request.Request(BASE + "/auth/login", method="POST")
req.add_header("Content-Type", "application/json")
payload = json.dumps({"username": "zhangsan", "password": "123456", "role": "tenant",
                      "captchaId": cid, "captchaCode": code}, ensure_ascii=False).encode("utf-8")
with urllib.request.urlopen(req, payload, timeout=20) as r:
    lg = json.loads(r.read().decode("utf-8"))
token = lg["data"]["token"]
print("\n----- 登录请求 POST /api/auth/login -----")
print("请求体： {\"username\":\"zhangsan\",\"password\":\"123456\",\"role\":\"tenant\",\"captchaId\":\"...\",\"captchaCode\":\"%s\"}" % code)
print("响应码： HTTP 200")
print("响应里的 token：", token[:40] + "..." + token[-12:], "（共 %d 字符）" % len(token))
print("token 段数：", len(token.split(".")), "（JWT 三段：头部.载荷.签名）")

print("\n========== 第三步：带着 Token 再访问同一个接口 ==========")
send("/favorites", "GET", None, token, "携带 Token 访问我的收藏")

print("\n========== 第四步：用一个乱写的 Token（模拟篡改）==========")
send("/favorites", "GET", None, "abc.def.ghi", "携带伪造 Token 访问")

print("\n========== 第五步：我的信息（证明 Token 里带的身份被识别）==========")
send("/auth/me", "GET", None, token, "携带 Token 查询当前登录用户")