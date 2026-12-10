# -*- coding: utf-8 -*-
"""
一次性演示：造一条测试房源 -> 用管理员接口删掉 -> 查 operation_log
目的：让"删除房源"这条操作日志真的出现在库里，答辩时可以直接指给老师看
"""
import base64
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")

BASE = "http://localhost:8080/api"
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"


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


def mysql(sql):
    p = subprocess.run([MYSQL, "-uroot", "-proot", "--default-character-set=utf8mb4", "-N", "-B", "-e", sql],
                       capture_output=True)
    return p.stdout.decode("utf-8", "ignore").strip()


print("=== 1. 服务检查 ===")
try:
    s, j = call("/health")
    print("健康检查 HTTP", s, j.get("data", {}).get("status"))
except Exception as e:
    print("后端没起来：", e)
    sys.exit(1)

print("\n=== 2. 取验证码并自动识别 ===")
s, j = call("/auth/captcha")
cid = j["data"]["captchaId"]
svg = base64.b64decode(j["data"]["image"].split(",", 1)[1]).decode("utf-8")
code = "".join(re.findall(r">([A-Z0-9])</text>", svg))
print("验证码识别结果：", code)

print("\n=== 3. 管理员登录 ===")
s, j = call("/auth/login", "POST", {
    "username": "admin", "password": "123456", "role": "admin",
    "captchaId": cid, "captchaCode": code
})
if not (j.get("data") or {}).get("token"):
    print("登录失败：", j)
    sys.exit(1)
token = j["data"]["token"]
print("登录成功，token 长度", len(token), "角色", j["data"]["role"])

print("\n=== 4. 造一条测试房源 ===")
before = mysql("USE yueju_rental; SELECT COUNT(*) FROM house;")
print("插入前房源总数：", before)
new_id = mysql("USE yueju_rental; INSERT INTO house (title, district, monthly_rent, type_id) "
               "VALUES ('西安路商圈·近地铁一室 1,100 元/月','沙河口区',1100,1); SELECT LAST_INSERT_ID();").splitlines()[-1]
print("新建房源 id =", new_id)

print("\n=== 5. 用接口删除它 ===")
s, j = call("/admin/houses/" + new_id, "DELETE", None, token)
print("HTTP", s, "返回：", json.dumps(j, ensure_ascii=False))

print("\n=== 6. 再删一个不存在的 id（对照）===")
s, j = call("/admin/houses/99999999", "DELETE", None, token)
print("HTTP", s, "返回：", json.dumps(j, ensure_ascii=False))

print("\n=== 7. 数据库核对 ===")
print("删除后房源总数：", mysql("USE yueju_rental; SELECT COUNT(*) FROM house;"))
print("该测试房源是否还在：", mysql("USE yueju_rental; SELECT COUNT(*) FROM house WHERE id=%s;" % new_id))

print("\n=== 8. operation_log 最新 5 条 ===")
print(mysql("USE yueju_rental; SELECT id, admin_id, module, action, target_id, detail, create_time "
            "FROM operation_log ORDER BY id DESC LIMIT 5;"))