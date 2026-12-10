# -*- coding: utf-8 -*-
"""
按编号真删一条房源（走后台接口，会写 operation_log），并把删前整行备份成恢复 SQL。
用法： python scripts\delete_house_by_id.py 1256
"""
import base64
import json
import re
import subprocess
import sys
import urllib.error
import urllib.request
import datetime

import pymysql

sys.stdout.reconfigure(encoding="utf-8")

BASE = "http://localhost:8080/api"
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
TARGET = int(sys.argv[1]) if len(sys.argv) > 1 else 1256
RESTORE_FILE = r"E:\hight  page\大作业\scripts\restore_house_%d.sql" % TARGET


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


def lit(v):
    if v is None:
        return "NULL"
    if isinstance(v, (int, float)):
        return str(v)
    if isinstance(v, datetime.datetime):
        return "'" + v.strftime("%Y-%m-%d %H:%M:%S") + "'"
    if isinstance(v, datetime.date):
        return "'" + v.strftime("%Y-%m-%d") + "'"
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


print("=== 1. 备份这条房源（删之前整行存下来，方便恢复）===")
conn = pymysql.connect(host="127.0.0.1", user="root", password="root",
                       database="yueju_rental", charset="utf8mb4",
                       cursorclass=pymysql.cursors.DictCursor)
with conn.cursor() as cur:
    cur.execute("SELECT * FROM house WHERE id=%s", (TARGET,))
    row = cur.fetchone()
if not row:
    print("房源 %d 不存在，先确认编号。" % TARGET)
    sys.exit(1)

cols = list(row.keys())
sql = "INSERT INTO house (%s) VALUES (%s);\n" % (
    ", ".join("`%s`" % c for c in cols),
    ", ".join(lit(row[c]) for c in cols),
)
with open(RESTORE_FILE, "w", encoding="utf-8") as f:
    f.write(sql)
print("标题：", row.get("title"))
print("恢复语句已存：", RESTORE_FILE)

print("\n=== 2. 删之前查一下，证明它在 ===")
print(mysql("USE yueju_rental; SELECT id, title, district, monthly_rent FROM house WHERE id=%d;" % TARGET))
print("当前房源总数：", mysql("USE yueju_rental; SELECT COUNT(*) FROM house;"))

print("\n=== 3. 管理员登录 ===")
s, j = call("/auth/captcha")
cid = j["data"]["captchaId"]
svg = base64.b64decode(j["data"]["image"].split(",", 1)[1]).decode("utf-8")
code = "".join(re.findall(r">([A-Z0-9])</text>", svg))
s, j = call("/auth/login", "POST", {
    "username": "admin", "password": "123456", "role": "admin",
    "captchaId": cid, "captchaCode": code
})
if not (j.get("data") or {}).get("token"):
    print("登录失败：", j)
    sys.exit(1)
token = j["data"]["token"]
print("登录成功，token 长度", len(token))

print("\n=== 4. 走后台接口删掉 %d ===" % TARGET)
s, j = call("/admin/houses/%d" % TARGET, "DELETE", None, token)
print("HTTP", s, "返回：", json.dumps(j, ensure_ascii=False))

print("\n=== 5. 删之后查，证明没了 ===")
print("该编号还剩几条：", mysql("USE yueju_rental; SELECT COUNT(*) FROM house WHERE id=%d;" % TARGET))
print("当前房源总数：", mysql("USE yueju_rental; SELECT COUNT(*) FROM house;"))

print("\n=== 6. 日志表最新 3 条 ===")
print(mysql("USE yueju_rental; SELECT id, admin_id, module, action, target_id, detail, create_time "
            "FROM operation_log ORDER BY id DESC LIMIT 3;"))
conn.close()