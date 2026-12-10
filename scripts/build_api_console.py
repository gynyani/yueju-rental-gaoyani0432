# -*- coding: utf-8 -*-
"""
根据 /v3/api-docs 自动生成一套"全中文接口测试台"静态页面。
输出：server/src/main/resources/static/doc/index.html
用法：python scripts/build_api_console.py
"""
import io
import json
import os

ROOT = r"E:\hight  page\大作业"
SRC = os.path.join(os.environ["TEMP"], "api-docs.json")
OUT = os.path.join(ROOT, "server", "src", "main", "resources", "static", "doc", "index.html")

GROUPS = [
    ("portal-controller", "门户 · 首页与房源", "公开"),
    ("catalog-controller", "门户 · 城市/小区/资讯", "公开"),
    ("tenant-controller", "租客中心", "需租客登录"),
    ("auth-controller", "登录与账号", "部分公开"),
    ("admin-controller", "后台管理", "需管理员登录"),
    ("ai-controller", "AI 智能助手", "部分需登录"),
    ("upload-controller", "上传与健康检查", "混合"),
]

NAMES = {
    # ---- 门户：首页与房源 ----
    ("GET", "/portal/home"): "首页聚合数据（含缓存 MISS/HIT 标记）",
    ("GET", "/portal/houses"): "房源列表（筛选 + 排序 + 分页）",
    ("GET", "/portal/houses/{id}"): "房源详情",
    ("GET", "/portal/houses/{id}/comments"): "房源评价列表",
    ("GET", "/portal/cities"): "城市列表（走 Redis 缓存）",
    ("GET", "/portal/cities/{code}"): "城市详情聚合",
    ("GET", "/portal/cities/{code}/districts"): "城市区域列表",
    ("GET", "/portal/banners"): "首页轮播图",
    ("GET", "/portal/meta"): "筛选选项字典（房型/朝向/装修等）",
    # ---- 门户：城市/小区/资讯 ----
    ("GET", "/portal/agents"): "经纪人列表",
    ("GET", "/portal/agents/{id}"): "经纪人详情",
    ("GET", "/portal/communities"): "小区列表",
    ("GET", "/portal/communities/{id}"): "小区详情",
    ("GET", "/portal/articles"): "资讯列表",
    ("GET", "/portal/articles/{id}"): "资讯详情",
    ("GET", "/portal/article-categories"): "资讯分类",
    ("GET", "/portal/market"): "租房行情统计",
    ("GET", "/portal/compare"): "房源对比",
    # ---- 租客中心 ----
    ("GET", "/favorites"): "我的收藏列表（不带头会 401）",
    ("POST", "/favorites"): "收藏房源",
    ("DELETE", "/favorites/{houseId}"): "取消收藏",
    ("GET", "/orders/my"): "我的租房订单",
    ("POST", "/orders"): "提交租房申请",
    ("PUT", "/orders/{id}/cancel"): "取消订单",
    ("GET", "/demands/my"): "我的求租需求",
    ("POST", "/demands"): "发布求租需求",
    ("GET", "/viewings/my"): "我的看房预约",
    ("POST", "/viewings"): "预约看房",
    ("GET", "/comments/my"): "我的评价",
    ("POST", "/comments"): "发表房源评价",
    ("GET", "/users/summary"): "个人数据统计",
    ("GET", "/users/overview"): "个人中心概览",
    # ---- 登录与账号 ----
    ("GET", "/auth/captcha"): "获取图形验证码",
    ("POST", "/auth/login"): "登录（拿 token）",
    ("POST", "/auth/register"): "注册租客账号",
    ("POST", "/auth/logout"): "退出登录",
    ("GET", "/auth/me"): "当前登录用户信息",
    ("PUT", "/auth/profile"): "修改个人资料",
    ("PUT", "/auth/password"): "修改密码",
    # ---- 后台管理 ----
    ("GET", "/admin/overview"): "后台数据概览",
    ("GET", "/admin/houses"): "后台房源列表",
    ("GET", "/admin/houses/{id}"): "后台房源详情",
    ("POST", "/admin/houses"): "新增房源",
    ("PUT", "/admin/houses/{id}"): "修改房源",
    ("PUT", "/admin/houses/status"): "房源上架 / 下架",
    ("DELETE", "/admin/houses/{id}"): "删除房源（答辩演示：404 与日志）",
    ("GET", "/admin/house-types"): "房型分类列表",
    ("POST", "/admin/house-types"): "新增房型分类",
    ("PUT", "/admin/house-types/{id}"): "修改房型分类",
    ("DELETE", "/admin/house-types/{id}"): "删除房型分类",
    ("GET", "/admin/users"): "用户列表",
    ("POST", "/admin/users"): "新增用户",
    ("PUT", "/admin/users/{id}"): "修改用户",
    ("PUT", "/admin/users/status"): "启用 / 禁用用户",
    ("DELETE", "/admin/users/{id}"): "删除用户",
    ("GET", "/admin/orders"): "订单列表",
    ("PUT", "/admin/orders/status"): "修改订单状态",
    ("DELETE", "/admin/orders/{id}"): "删除订单",
    ("GET", "/admin/viewings"): "看房预约列表",
    ("PUT", "/admin/viewings/status"): "修改预约状态",
    ("GET", "/admin/demands"): "求租需求列表",
    ("PUT", "/admin/demands/status"): "修改需求状态",
    ("DELETE", "/admin/demands/{id}"): "删除求租需求",
    ("GET", "/admin/comments"): "评价管理列表",
    ("PUT", "/admin/comments/show"): "评价显示 / 隐藏",
    ("DELETE", "/admin/comments/{id}"): "删除评价",
    ("GET", "/admin/banners"): "轮播图列表",
    ("POST", "/admin/banners"): "新增 / 修改轮播图",
    ("PUT", "/admin/banners/{id}/status"): "轮播图上架 / 下架",
    ("DELETE", "/admin/banners/{id}"): "删除轮播图",
    ("GET", "/admin/articles"): "资讯管理列表",
    ("PUT", "/admin/articles/{id}/status"): "资讯上架 / 下架",
    ("DELETE", "/admin/articles/{id}"): "删除资讯",
    ("GET", "/admin/communities"): "小区管理列表",
    ("PUT", "/admin/communities/{id}/status"): "小区上架 / 下架",
    ("GET", "/admin/agents"): "经纪人列表",
    ("PUT", "/admin/agents/{id}/status"): "启用 / 停用经纪人",
    ("GET", "/admin/logs"): "操作日志（谁在何时做了什么）",
    ("GET", "/admin/cache/stats"): "Redis 缓存统计（命中率/可用性）",
    ("POST", "/admin/cache/clear"): "清空 Redis 缓存",
    ("GET", "/admin/ai-runs"): "AI 调用记录",
    ("GET", "/admin/ai-meta"): "AI 模型信息",
    # ---- AI ----
    ("GET", "/ai/info"): "AI 功能说明",
    ("POST", "/ai/advisor/plan"): "AI 选房方案",
    ("POST", "/ai/advisor/stream"): "AI 选房方案（流式）",
    ("POST", "/ai/contract/review"): "AI 合同风险审查",
    ("POST", "/ai/vision/analyze"): "AI 图片识别（Vision）",
    ("POST", "/admin/ai/copy"): "AI 文案生成",
    ("POST", "/admin/ai/insight"): "AI 经营洞察",
    # ---- 上传与健康 ----
    ("POST", "/admin/upload"): "上传图片（返回 /api/uploads/ 地址）",
    ("GET", "/health"): "健康检查",
}

# 需要登录的分组
AUTH = {
    "tenant-controller": "tenant",
    "admin-controller": "admin",
}


def sample_from_schema(schemas, ref):
    name = ref.split("/")[-1]
    sch = schemas.get(name, {})
    props = sch.get("properties", {})
    obj = {}
    for k, v in list(props.items())[:8]:
        t = v.get("type")
        if t == "integer" or t == "number":
            obj[k] = 0
        elif t == "boolean":
            obj[k] = True
        elif t == "array":
            obj[k] = []
        elif "$ref" in v:
            obj[k] = {}
        else:
            obj[k] = ""
    return obj


def main():
    d = json.load(io.open(SRC, encoding="utf-8"))
    schemas = d.get("components", {}).get("schemas", {})
    ops = []
    for path, item in d["paths"].items():
        for m, op in item.items():
            if m not in ("get", "post", "put", "delete", "patch"):
                continue
            tag = (op.get("tags") or ["upload-controller"])[0]
            params = []
            for prm in op.get("parameters", []):
                if prm.get("in") == "header":
                    continue
                params.append({
                    "n": prm.get("name"),
                    "in": prm.get("in"),
                    "req": bool(prm.get("required")),
                    "t": (prm.get("schema") or {}).get("type", "string"),
                })
            body = None
            rb = op.get("requestBody")
            if rb:
                content = (rb.get("content") or {})
                key = "application/json" if "application/json" in content else list(content)[0]
                schema = content.get(key, {}).get("schema", {})
                if "$ref" in schema:
                    body = json.dumps(sample_from_schema(schemas, schema["$ref"]), ensure_ascii=False, indent=2)
                elif schema.get("type") == "array":
                    body = "[]"
                else:
                    body = "{}"
            ops.append({
                "g": tag,
                "m": m.upper(),
                "p": path,
                "n": NAMES.get((m.upper(), path), op.get("operationId", path)),
                "auth": AUTH.get(tag) or ("admin" if path.startswith("/admin") else ""),
                "params": params,
                "body": body,
            })

    order = {k: i for i, (k, _, _) in enumerate(GROUPS)}
    ops.sort(key=lambda o: (order.get(o["g"], 99), o["p"], o["m"]))

    groups_js = json.dumps([{"k": k, "n": n, "tip": t} for k, n, t in GROUPS], ensure_ascii=False)
    ops_js = json.dumps(ops, ensure_ascii=False)

    html = HTML.replace("@@GROUPS@@", groups_js).replace("@@OPS@@", ops_js)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    io.open(OUT, "w", encoding="utf-8", newline="\n").write(html)
    print("已生成 %s，共 %d 个接口，%d 字节" % (OUT, len(ops), len(html)))


HTML = r"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>悦居·全国租房平台 · 接口测试台</title>
<style>
  * { box-sizing: border-box; }
  body { margin:0; font-family:"Microsoft YaHei","PingFang SC",sans-serif; background:#f7f3ec; color:#243b36; }
  header { background:#0e3b36; color:#f6f1e6; padding:14px 22px; display:flex; align-items:center; gap:16px; flex-wrap:wrap; }
  header h1 { font-size:18px; margin:0; font-weight:600; letter-spacing:.5px; }
  header .who { margin-left:auto; font-size:13px; opacity:.9; }
  .bar { background:#fffdf8; border-bottom:1px solid #e6ddcd; padding:12px 22px; display:flex; gap:10px; align-items:center; flex-wrap:wrap; }
  .bar input, .bar select { padding:7px 10px; border:1px solid #d8cdb8; border-radius:6px; font-size:13px; background:#fff; }
  .bar input[type=text] { width:130px; }
  .bar .cap { height:38px; border:1px solid #d8cdb8; border-radius:6px; cursor:pointer; background:#f3efe6; }
  button { padding:7px 14px; border:none; border-radius:6px; background:#0e3b36; color:#f6f1e6; font-size:13px; cursor:pointer; }
  button:hover { background:#14524a; }
  button.ghost { background:#e9e2d4; color:#0e3b36; }
  .wrap { display:flex; gap:0; align-items:flex-start; }
  nav { width:230px; padding:16px 12px; position:sticky; top:0; }
  nav a { display:block; padding:8px 10px; border-radius:6px; color:#24524a; text-decoration:none; font-size:13px; margin-bottom:4px; }
  nav a:hover { background:#ece5d6; }
  nav a .tip { display:block; font-size:11px; color:#8b8067; margin-top:2px; }
  main { flex:1; padding:16px 24px 60px; max-width:1100px; }
  h2.sec { font-size:15px; margin:26px 0 10px; padding-left:10px; border-left:4px solid #c9a86a; color:#0e3b36; }
  .card { background:#fffdf8; border:1px solid #e6ddcd; border-radius:8px; margin-bottom:10px; overflow:hidden; }
  .head { display:flex; align-items:center; gap:10px; padding:10px 14px; cursor:pointer; }
  .head:hover { background:#faf6ec; }
  .m { font-size:11px; font-weight:700; color:#fff; padding:3px 8px; border-radius:4px; letter-spacing:.5px; }
  .m.GET { background:#2f7d6d; } .m.POST { background:#b07d2b; } .m.PUT { background:#4a6fa5; } .m.DELETE { background:#a54a4a; }
  .p { font-family:Consolas,monospace; font-size:13px; color:#3d4f4a; }
  .n { font-size:13px; color:#0e3b36; margin-left:auto; text-align:right; }
  .lock { font-size:11px; color:#a57a2b; border:1px solid #e0cfa8; border-radius:4px; padding:2px 6px; }
  .body { display:none; padding:12px 14px; border-top:1px dashed #e6ddcd; background:#fffefb; }
  .card.open .body { display:block; }
  .row { display:flex; gap:10px; align-items:center; margin-bottom:8px; flex-wrap:wrap; }
  .row label { font-size:13px; color:#5b6b66; min-width:110px; }
  .row input, .row textarea { border:1px solid #d8cdb8; border-radius:6px; padding:6px 9px; font-size:13px; }
  .row input { width:220px; }
  .row textarea { width:100%; min-height:110px; font-family:Consolas,monospace; }
  .out { margin-top:10px; font-size:13px; }
  .out pre { background:#0e3b36; color:#e8f2ea; padding:12px; border-radius:6px; overflow:auto; max-height:340px; font-size:12px; line-height:1.6; }
  .ok { color:#2f7d6d; font-weight:700; } .bad { color:#a54a4a; font-weight:700; }
  .hint { font-size:12px; color:#8b8067; margin:4px 0 10px; }
  .search { width:260px; }
</style>
</head>
<body>
<header>
  <h1>悦居 · 全国租房平台　接口测试台</h1>
  <span class="who" id="who">未登录</span>
</header>

<div class="bar">
  <span style="font-size:13px;color:#5b6b66;">登录：</span>
  <input id="u" type="text" placeholder="用户名" value="zhangsan">
  <input id="p" type="password" placeholder="密码" value="123456">
  <select id="r">
    <option value="tenant">租客</option>
    <option value="admin">管理员</option>
  </select>
  <img id="cap" class="cap" title="点击刷新验证码" alt="验证码">
  <input id="cc" type="text" placeholder="验证码" style="width:90px;">
  <button onclick="login()">登录</button>
  <button class="ghost" onclick="logout()">退出</button>
  <span style="margin-left:auto;font-size:12px;color:#8b8067;">接口地址：<span id="base"></span></span>
</div>

<div class="bar">
  <input class="search" id="q" type="text" placeholder="搜接口：房源、收藏、缓存…" oninput="render()">
  <span class="hint" id="cnt" style="margin:0;"></span>
</div>

<div class="wrap">
  <nav id="nav"></nav>
  <main id="main"></main>
</div>

<script>
const GROUPS = @@GROUPS@@;
const OPS = @@OPS@@;
const BASE = (location.pathname.replace(/\/doc\/index\.html$/, "") || "/api");
const TOKEN_KEY = "yueju_doc_token";
let stat = JSON.parse(localStorage.getItem("yueju_doc_stat") || "{}");

document.getElementById("base").textContent = BASE;
render();
loadCaptcha();
refreshWho();

function token() { return localStorage.getItem(TOKEN_KEY) || ""; }
function refreshWho() {
  const t = token();
  const s = JSON.parse(localStorage.getItem("yueju_doc_user") || "null");
  document.getElementById("who").textContent = t && s
    ? "已登录：" + (s.name || s.username) + "（" + (s.role === "admin" ? "管理员" : "租客") + "）"
    : "未登录";
}

async function loadCaptcha() {
  try {
    const r = await fetch(BASE + "/auth/captcha");
    const j = await r.json();
    if (j.code === 200 && j.data) {
      document.getElementById("cap").src = j.data.image;
      document.getElementById("cap").dataset.id = j.data.captchaId;
    }
  } catch (e) {}
}

async function login() {
  const body = {
    username: document.getElementById("u").value.trim(),
    password: document.getElementById("p").value,
    role: document.getElementById("r").value,
    captchaId: document.getElementById("cap").dataset.id,
    captchaCode: document.getElementById("cc").value.trim()
  };
  try {
    const r = await fetch(BASE + "/auth/login", {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body)
    });
    const j = await r.json();
    if (j.code === 200 && j.data && j.data.token) {
      localStorage.setItem(TOKEN_KEY, j.data.token);
      localStorage.setItem("yueju_doc_user", JSON.stringify({ name: j.data.name, role: j.data.role }));
      refreshWho();
      alert("登录成功：" + (j.data.name || body.username) + "，后面需要登录的接口会自动带 token。");
    } else {
      alert("登录失败：" + (j.message || "请检查用户名/密码/验证码"));
      loadCaptcha();
    }
  } catch (e) { alert("请求失败：" + e.message); }
}

function logout() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem("yueju_doc_user");
  refreshWho();
}

function render() {
  const q = document.getElementById("q").value.trim().toLowerCase();
  const nav = document.getElementById("nav");
  const main = document.getElementById("main");
  nav.innerHTML = "";
  main.innerHTML = "";
  let count = 0;
  GROUPS.forEach(g => {
    const list = OPS.filter(o => o.g === g.k && (!q || (o.p + o.n + o.m).toLowerCase().includes(q)));
    if (!list.length) return;
    const a = document.createElement("a");
    a.href = "javascript:void(0)";
    a.innerHTML = g.n + '<span class="tip">' + g.tip + " · " + list.length + " 个</span>";
    a.onclick = () => document.getElementById("sec_" + g.k).scrollIntoView({ behavior: "smooth" });
    nav.appendChild(a);

    const h = document.createElement("h2");
    h.className = "sec"; h.id = "sec_" + g.k;
    h.textContent = g.n + "（" + g.tip + "）";
    main.appendChild(h);

    list.forEach((o, i) => {
      count++;
      const id = g.k + "_" + i;
      const card = document.createElement("div");
      card.className = "card";
      card.id = id;
      card.innerHTML = '<div class="head" onclick="this.parentNode.classList.toggle(\'open\')">'
        + '<span class="m ' + o.m + '">' + o.m + '</span>'
        + '<span class="p">' + o.p + '</span>'
        + (o.auth ? '<span class="lock">' + (o.auth === "admin" ? "需管理员" : "需租客") + '登录</span>' : '')
        + '<span class="n">' + o.n + '</span></div>';
      const body = document.createElement("div");
      body.className = "body";
      let fields = "";
      o.params.forEach(prm => {
        const label = (prm.in === "path" ? "路径参数 " : "查询参数 ") + prm.n + (prm.req ? "（必填）" : "（可选）");
        fields += '<div class="row"><label>' + label + '</label><input data-k="' + prm.n + '" data-in="' + prm.in + '" placeholder="输入 ' + prm.n + '"></div>';
      });
      if (o.body !== null) {
        fields += '<div class="row"><label>请求体 JSON</label></div>'
          + '<div class="row"><textarea data-k="__body">' + esc(o.body) + '</textarea></div>';
      }
      body.innerHTML = fields
        + '<div class="row"><button onclick="send(\'' + id + '\')">发送请求</button>'
        + '<button class="ghost" onclick="this.closest(\'.body\').querySelector(\'.out\').innerHTML=\'\'">清空结果</button></div>'
        + '<div class="out"></div>';
      card.appendChild(body);
      card._op = o;
      main.appendChild(card);
    });
  });
  document.getElementById("cnt").textContent = q ? "匹配 " + count + " 个接口" : "共 " + count + " 个接口";
}

function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;"); }

async function send(id) {
  const card = document.getElementById(id);
  const op = card._op;
  const out = card.querySelector(".out");
  let url = BASE + op.p;
  const qs = [];
  card.querySelectorAll("input[data-k]").forEach(inp => {
    const v = inp.value.trim();
    if (!v) return;
    if (inp.dataset.in === "path") url = url.replace("{" + inp.dataset.k + "}", encodeURIComponent(v));
    else qs.push(inp.dataset.k + "=" + encodeURIComponent(v));
  });
  if (qs.length) url += (url.includes("?") ? "&" : "?") + qs.join("&");
  const opt = { method: op.m, headers: {} };
  if (token()) opt.headers["Authorization"] = "Bearer " + token();
  const ta = card.querySelector("textarea[data-k='__body']");
  if (ta) {
    opt.headers["Content-Type"] = "application/json";
    opt.body = ta.value;
  }
  out.innerHTML = '<span style="color:#8b8067;">请求中…</span>';
  const t0 = performance.now();
  try {
    const r = await fetch(url, opt);
    const ms = Math.round(performance.now() - t0);
    let text = await r.text();
    let pretty = text;
    try { pretty = JSON.stringify(JSON.parse(text), null, 2); } catch (e) {}
    const cls = r.ok ? "ok" : "bad";
    const cn = { 200: "成功", 400: "请求有误", 401: "未登录/登录失效", 403: "没有权限", 404: "资源不存在", 500: "服务器异常" }[r.status] || "";
    out.innerHTML = '<div class="' + cls + '">HTTP ' + r.status + " " + cn + "　耗时 " + ms + " ms</div>"
      + '<pre>' + esc(pretty) + '</pre>';
  } catch (e) {
    out.innerHTML = '<div class="bad">请求发不出去：' + esc(e.message) + '</div><div class="hint">检查后端是否启动（8080），以及页面地址是否带 /api。</div>';
  }
}
</script>
</body>
</html>
"""

if __name__ == "__main__":
    main()