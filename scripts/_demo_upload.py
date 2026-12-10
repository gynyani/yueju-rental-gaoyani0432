# -*- coding: utf-8 -*-
"""第 42 题演示：管理员上传一张图 -> 拿到访问路径 -> 验证这个路径能直接打开 -> 看库里存的是什么"""
import base64
import json
import re
import sys
import urllib.error
import urllib.request
import uuid

sys.stdout.reconfigure(encoding="utf-8")
BASE = "http://localhost:8080/api"
LOCAL_IMG = r"E:\hight  page\大作业\web\assets\images\listings\cover-0001.jpg"


def call(path, method="GET", body=None, token=None):
    req = urllib.request.Request(BASE + path, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    data = json.dumps(body, ensure_ascii=False).encode("utf-8") if body is not None else None
    try:
        with urllib.request.urlopen(req, data, timeout=30) as r:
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
print("管理员登录成功")

data = open(LOCAL_IMG, "rb").read()
boundary = "----YJ" + uuid.uuid4().hex
body = b""
body += ("--%s\r\nContent-Disposition: form-data; name=\"file\"; filename=\"demo-cover.jpg\"\r\n"
         "Content-Type: image/jpeg\r\n\r\n" % boundary).encode("utf-8")
body += data
body += ("\r\n--%s--\r\n" % boundary).encode("utf-8")

req = urllib.request.Request(BASE + "/admin/upload", method="POST", data=body)
req.add_header("Content-Type", "multipart/form-data; boundary=" + boundary)
req.add_header("Authorization", "Bearer " + token)
print("\n请求：POST /api/admin/upload （multipart/form-data，字段名 file，文件 demo-cover.jpg，%d KB）" % (len(data) // 1024))
with urllib.request.urlopen(req, timeout=30) as r:
    resp = json.loads(r.read().decode("utf-8"))
print("响应：", json.dumps(resp, ensure_ascii=False))

url = resp["data"]["url"]
print("\n数据库里会存这个字符串：", url)

full = "http://localhost:8080" + url
print("\n验证这个路径能直接打开：", full)
try:
    with urllib.request.urlopen(full, timeout=20) as r2:
        print("HTTP", r2.status, "Content-Type:", r2.headers.get("Content-Type"), "大小", len(r2.read()), "字节")
except Exception as e:
    print("打不开：", e)