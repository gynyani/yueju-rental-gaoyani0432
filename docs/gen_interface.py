# -*- coding: utf-8 -*-
"""从 Spring MVC 控制器源码抽取接口清单，配合实测响应生成接口文档。"""
import json
import re
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

SRC = Path(r"E:\hight  page\大作业\server\src\main\java\com\yueju")
SAMPLES = Path(r"E:\hight  page\大作业\docs\samples.json")
OUT = Path(r"E:\hight  page\大作业\docs\24001010432-高亚妮-interface.md")

ORDER = ["PortalController", "CatalogController", "AuthController", "TenantController",
         "AdminController", "AiController", "UploadController"]

MODULE = {
    "PortalController": "门户（城市 / 房源 / 首页）",
    "CatalogController": "门户（小区 / 经纪人 / 资讯 / 行情）",
    "AuthController": "登录注册与账号",
    "TenantController": "租客中心",
    "AdminController": "管理后台",
    "AiController": "AI 能力",
    "UploadController": "上传与健康检查",
}

MAP_RE = re.compile(r'@(Get|Post|Put|Delete)Mapping\((?:value\s*=\s*)?"([^"]*)"')
CLASS_RE = re.compile(r'@RequestMapping\("([^"]*)"\)')


def params_of(signature):
    """从方法签名里取参数列表：@RequestParam / @PathVariable / @RequestBody"""
    sig = " ".join(signature.split())
    out = []
    for m in re.finditer(r'@(RequestParam|PathVariable)\((.*?)\)\s*([\w<>\[\]\.\s,]+?)\s+(\w+)\s*[,)]', sig):
        kind, meta, typ, name = m.groups()
        nm = re.search(r'(?:name|value)\s*=\s*"([^"]+)"', meta)
        dv = re.search(r'defaultValue\s*=\s*"?([^",)]*)"?', meta)
        req = 'required = false' not in meta
        label = nm.group(1) if nm else name
        extra = f"，默认 {dv.group(1)}" if dv and dv.group(1) else ""
        out.append(f"`{label}`（{typ}，{'必填' if req else '可选'}{extra}）")
    for m in re.finditer(r'@RequestBody\s+([\w<>\[\]\.\s,]+?)\s+(\w+)\s*\)', sig):
        out.append(f"`body`（{m.group(1)}）")
    return out


records = {}
dto_dir = SRC / "dto"
for f in dto_dir.glob("*.java"):
    text = f.read_text(encoding="utf-8")
    fields = re.findall(r'private\s+([\w<>]+)\s+(\w+);', text)
    records[f.stem] = fields

sections = []
total = 0
_files = sorted((SRC / "controller").glob("*Controller.java"),
                key=lambda p: ORDER.index(p.stem) if p.stem in ORDER else 99)
for f in _files:
    text = f.read_text(encoding="utf-8")
    cm = CLASS_RE.search(text)
    prefix = cm.group(1) if cm else ""
    lines = text.splitlines()
    rows = []
    for i, line in enumerate(lines):
        m = MAP_RE.search(line)
        if not m:
            continue
        method, path = m.groups()
        sig = lines[i + 1] if "public" in lines[i + 1] else lines[i]
        j = i + 1
        sig = lines[j]
        while "{" not in sig and j < len(lines) - 1:
            j += 1
            sig += " " + lines[j]
        sig = sig.split("{")[0]
        ret = re.search(r'public\s+([\w<>,\[\]\? ]+)\s+\w+\s*\(', sig)
        ret_type = (ret.group(1).strip() if ret else "Result")
        full = prefix + path
        need = "—"
        if full.startswith("/admin"):
            need = "管理员 token（role=admin）"
        elif full.split("?")[0].startswith(("/favorites", "/viewings", "/orders", "/demands",
                                           "/comments", "/users", "/auth/me", "/auth/profile",
                                           "/auth/password")):
            need = "租客 token（role=tenant）"
        rows.append((method.upper(), full, params_of(sig), ret_type, need))
        total += 1
    name = f.stem
    sections.append((MODULE.get(name, name), name, rows))

samples = json.loads(SAMPLES.read_text(encoding="utf-8"))

# 每个接口对应一个真实响应示例：按模块映射到最贴近的实测样例
SAMPLE_MAP = {
    "/health": "health", "/portal/home": "home", "/portal/banners": "banners",
    "/portal/cities": "cities", "/portal/cities/{code}": "city",
    "/portal/cities/{code}/districts": "city", "/portal/houses": "houses",
    "/portal/houses/{id}": "house", "/portal/houses/{id}/comments": "comments",
    "/portal/meta": "meta", "/portal/communities": "communities",
    "/portal/communities/{id}": "communities", "/portal/agents": "agents",
    "/portal/agents/{id}": "agents", "/portal/articles": "articles",
    "/portal/article-categories": "articles", "/portal/articles/{id}": "articles",
    "/portal/market": "market", "/portal/compare": "compare",
    "/auth/captcha": "captcha", "/auth/me": "me", "/users/overview": "overview",
    "/favorites": "favorites", "/viewings/my": "myViewings",
    "/orders/my": "myOrders", "/admin/overview": "adminOverview",
    "/admin/houses": "adminHouses", "/admin/users": "adminUsers",
    "/admin/banners": "adminBanners", "/admin/ai-runs": "adminAiRuns",
    "/ai/info": "aiInfo",
}

buf = []
buf.append("# 悦居 · 全国租房平台 接口文档\n")
buf.append("**姓名：高亚妮　学号：24001010432　班级项目：《高级网页设计 I》三级项目**\n")
buf.append("## 一、通用约定\n")
buf.append("| 项目 | 说明 |\n| --- | --- |\n"
           "| 服务地址 | 本地 `http://localhost:8080`，接口统一前缀 `/api` |\n"
           "| 传输格式 | 请求与响应均为 `application/json; charset=UTF-8`；AI 流式接口为 `text/event-stream` |\n"
           "| 鉴权方式 | 登录后返回 `token`，需鉴权的接口在请求头带 `Authorization: Bearer <token>` |\n"
           "| 统一响应 | `{ code, message, data, timestamp }`，`code=200` 表示成功，`401` 未登录/令牌失效，`400` 参数错误 |\n"
           "| 跨域 | 后端 `CorsRegistry` 放行所有来源与方法，便于本地 5173 静态站与 `file://` 的 APP 直接调用 |\n"
           "| 测试账号 | 租客 `zhangsan / 123456`，管理员 `admin / 123456` |\n")
buf.append("\n统一响应示例（`GET /api/health`，实测）：\n")
buf.append("```json\n" + json.dumps(samples["health"], ensure_ascii=False, indent=2) + "\n```\n")
buf.append(f"\n本文档共 **{total} 个接口**，按模块分组；每个接口给出路径、方法、请求参数、鉴权要求与真实响应示例（示例为 2026-12-07 本机实测数据截取）。\n")

for title, name, rows in sections:
    buf.append(f"\n## {title}\n")
    buf.append("| # | 方法 | 路径（前缀 /api） | 请求参数 | 鉴权 | 返回 |\n| --- | --- | --- | --- | --- | --- |\n")
    for idx, (method, path, params, ret, need) in enumerate(rows, 1):
        buf.append(f"| {idx} | {method} | `{path}` | {'、'.join(params) if params else '无'} | {need} | `{ret}` |\n")
    # 该模块的响应示例
    buf.append("\n<details><summary>真实响应示例</summary>\n\n")
    used = set()
    for method, path, params, ret, need in rows:
        key = SAMPLE_MAP.get(path)
        if not key or key in used:
            continue
        used.add(key)
        payload = samples.get(key)
        body = json.dumps(payload, ensure_ascii=False, indent=2)
        if len(body) > 2400:
            body = body[:2400] + "\n…（超出部分省略）"
        buf.append(f"**`{method} {('/api' + path)}`**\n\n")
        buf.append("```json\n" + body + "\n```\n\n")
    if not used:
        buf.append("该模块接口为写操作，返回结构均为统一响应体，`data` 为布尔值或新建记录的主键，"
                   "成功示例见上节 `GET /api/health`。\n\n")
    buf.append("</details>\n")

# 请求体字段说明
buf.append("\n## 二、主要请求体字段（POST / PUT）\n")
FIELD_DOC = {
    "LoginRequest": "登录：`username`、`password` 必填，`role` 取 `tenant`（租客）或 `admin`（管理员），`captcha` 图形验证码",
    "RegisterRequest": "注册：`username`、`password`、`nickname`、`phone`、`email`、`captcha`",
    "BookingRequest": "预约看房：`houseId`、`name`、`phone`、`visitDate`(yyyy-MM-dd)、`timeSlot`、`remark`",
    "OrderApplyRequest": "租房申请：`houseId`、`startDate`、`months`、`remark`",
    "DemandRequest": "求租需求：`demandType`、`district`、`layout`、`budgetMin`、`budgetMax`、`moveInDate`、`contact`、`phone`、`remark`",
    "CommentRequest": "房源评价：`houseId`、`content`、`score`(1-5)",
    "ProfileRequest": "资料修改：`nickname`、`phone`、`email`、`avatar`",
    "PasswordRequest": "改密码：`oldPassword`、`newPassword`",
}
buf.append("| DTO | 字段与含义 |\n| --- | --- |\n")
for dto, desc in FIELD_DOC.items():
    buf.append(f"| `{dto}` | {desc} |\n")
buf.append("| `Map<String,Long>` | 收藏接口直接收 `{\"houseId\": 1261}`；后台批量状态接口收 `{\"ids\":[1,2],\"status\":1}` |\n")

buf.append("\n## 三、AI 接口补充说明\n")
buf.append("- `POST /api/ai/advisor/plan`：非流式选房，返回完整报告 Markdown，实测耗时 35 秒左右；\n"
           "- `POST /api/ai/advisor/stream`：SSE 流式，事件体为 `{step, text}`，前端边收边渲染；\n"
           "- `POST /api/ai/vision/analyze`：多模态看房，入参 `{images:[base64 或 URL], question}`；\n"
           "- `POST /api/ai/contract/review`：入参 `{filename, content}`，返回风险分与条款清单；\n"
           "- `GET /api/ai/info`：返回当前模型、是否就绪、知识库片段数，实测见上方示例。\n")

OUT.write_text("".join(buf), encoding="utf-8")
print("written", OUT, "endpoints:", total)