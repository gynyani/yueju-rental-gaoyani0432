# -*- coding: utf-8 -*-
"""按项目事实填充报告模板；保留原模板样式/编号/表格/固定文案。"""
import copy
import shutil
from pathlib import Path

from docx import Document
from docx.shared import Cm, Pt
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.text.paragraph import Paragraph
from PIL import Image


def picture_size(path, max_w=11.0, max_h=22.0):
    im = Image.open(str(path))
    w, h = im.size
    ratio = h / w
    w_cm = max_w
    h_cm = w_cm * ratio
    if h_cm > max_h:
        h_cm = max_h
        w_cm = h_cm / ratio
    return Cm(w_cm)

WORK = Path(r"E:\hight  page\大作业\docs\report_work")
SRC = WORK / "source.docx"
MOCK = Path(r"E:\hight  page\大作业\design\mockups")
OUT = Path(r"E:\hight  page\大作业\docs\24001010432-高亚妮.docx")

shutil.copy2(SRC, OUT)
doc = Document(str(OUT))


def set_cell_text(cell, text):
    """保留首段首 run 的格式，写入整段文本；清掉其余 run 与多余段落。"""
    paras = cell.paragraphs
    first = paras[0]
    # 删除多余段落
    for extra in paras[1:]:
        extra._p.getparent().remove(extra._p)
    runs = first.runs
    if runs:
        runs[0].text = text
        for r in runs[1:]:
            r._r.getparent().remove(r._r)
    else:
        first.add_run(text)


def add_cell_paragraph(cell, text):
    p = cell.add_paragraph()
    p.add_run(text)
    return p


# ---------- 1. 封面信息表 ----------
t0 = doc.tables[0]
set_cell_text(t0.rows[0].cells[1], "24001010432")
set_cell_text(t0.rows[0].cells[3], "高亚妮")

# ---------- 2. 需求表 ----------
t1 = doc.tables[1]
rows = {r.cells[0].text.strip(): r for r in t1.rows}

def fill(label, text):
    set_cell_text(rows[label].cells[1], text)

fill("项目名称", "悦居·全国租房平台（Web 全栈租房信息门户）")
fill("选题来源", "□ 给定题目　　☑ 自拟题目")
fill("所选端", "☑ PC 端　　□ 移动端")
fill("后端路径", "☑ 全栈　　□ Baas　　□ mock")
fill("AI 编程工具", "豆包 AI 助手（代码辅助、报错排查与文档整理）")
fill("使用大模型",
     "文本模型 deepseek-ai/DeepSeek-V4-Flash；多模态模型 Qwen/Qwen3-Omni-30B-A3B-Instruct"
     "（失败降级 Qwen/Qwen3-VL-32B-Instruct），经 SiliconFlow OpenAI 兼容接口调用")
# 发布地址：两条仓库
addr_cell = rows["发布地址"].cells[1]
set_cell_text(addr_cell, "Gitee：https://gitee.com/gaoyanigikx/yueju-rental-0432-gyn.git")
add_cell_paragraph(addr_cell, "GitHub：https://github.com/gynyani/yueju-rental-0432-gyn.git")

fill("前台页面数量", "22 个")
js_names = ("房源筛选与关键词搜索、分页、收藏切换、表单校验与图形验证码、房源画廊切换、"
            "个人中心 Tab、弹窗确认、SSE 流式报告、合同条款展开、Canvas 图表、租金计算器、"
            "后台搜索/分页/CRUD、导航收缩与移动端菜单、滚动揭示与数字滚动、房源对比、"
            "小区/经纪人/资讯筛选分页、行情区域切换与 Canvas 走势")
fill("JavaScript效果数量和名称", "17 个，包括：" + js_names)
fill("动画数量", "9 处")
fill("前端使用接口数量", "79 个")
fill("后台管理实体数量", "12 个")
fill("扩展功能或技术",
     "Redis 缓存、JWT 鉴权与 BCrypt 密码加密、SVG 图形验证码、SSE 流式输出、TF-IDF RAG 知识检索、"
     "六步选房 Agent、Canvas 数据图表、多模态看图估价、安卓 WebView APP、全局异常处理与 "
     "Bean Validation 参数校验、操作日志与 AI 调用审计")
# 开发起止时间：保留模板占位，不编造具体日期

# ---------- 3. 页面截图 ----------
IMG_MAP = {
    "首页实现图": "web-friendly-index.png",
    "栏目 / 列表页实现图": "web-friendly-houses.png",
    "内容 / 详情页实现图": "03-house-detail.png",
    "个人中心（我的）实现图": "08-me.png",
    "登录 / 注册页实现图": "web-friendly-login.png",
    "其他页面实现图（如LLM调用）": "web-friendly-advisor.png",
    "后台管理 / 仪表盘截图": "11-admin-dashboard.png",
    "AI 工具使用截图": "04b-ai-advisor-result.png",
}


def next_paragraph(p):
    el = p._p.getnext()
    while el is not None and not el.tag.endswith("}p"):
        el = el.getnext()
    return Paragraph(el, p._parent) if el is not None else None


def insert_image_after_title(title_text, img_name):
    for p in doc.paragraphs:
        if p.text.strip() == title_text:
            target = next_paragraph(p)
            if target is None:
                return
            run = target.add_run()
            run.add_picture(str(MOCK / img_name), width=picture_size(MOCK / img_name))
            target.alignment = 1  # center
            return


for title, img in IMG_MAP.items():
    insert_image_after_title(title, img)

# ---------- 4. 第三部分：AI 使用说明与项目总结 ----------
def find_heading(text):
    for p in doc.paragraphs:
        if p.text.strip() == text:
            return p
    raise RuntimeError("heading not found: " + text)


def new_paragraph_after(anchor_p):
    new_p = OxmlElement("w:p")
    anchor_p._p.addnext(new_p)
    return Paragraph(new_p, anchor_p._parent)


def add_body(anchor, text):
    p = new_paragraph_after(anchor)
    p.style = doc.styles["Normal"]
    pPr = p._p.get_or_add_pPr()
    ind = OxmlElement("w:ind")
    ind.set(qn("w:firstLineChars"), "200")
    ind.set(qn("w:firstLine"), "420")
    pPr.append(ind)
    run = p.add_run(text)
    run.font.size = Pt(10.5)
    return p


def add_subhead(anchor, text):
    p = new_paragraph_after(anchor)
    p.style = doc.styles["Subhead"]
    p.add_run(text)
    return p


heading = find_heading("三、AI 使用说明与项目总结")

# 顺序：标题后依次插入；为保持正文顺序，用 anchor 链式 addnext
anchor = heading

# 3.1 小标题
anchor = add_subhead(anchor, "3.1　AI 使用说明")
sec31 = [
    "开发辅助：本项目在开发过程中使用豆包 AI 助手辅助进行需求梳理、前后端代码编写、报错排查、接口与文档整理，关键方案与代码均由本人确认后落地。",
    "接入的大模型：系统通过 SiliconFlow OpenAI 兼容接口接入两类模型——文本模型 deepseek-ai/DeepSeek-V4-Flash，用于选房顾问、合同审查、口碑洞察与房源文案；多模态模型 Qwen/Qwen3-Omni-30B-A3B-Instruct，失败时自动降级到 Qwen/Qwen3-VL-32B-Instruct，用于室内图片识别估价。",
    "功能与审计：大模型共落地五个功能，分别为 AI 选房 Agent（需求结构化、候选召回、通勤租金工具、RAG、流式报告、安全守卫六步）、合同风险审查、房源口碑洞察、房源文案生成、多模态看图估价。每次调用把模型、提示词版本、token 用量、耗时与状态写入 ai_run 表，合同审查结果另存 ai_contract_review；前端与安卓 APP 均不持有 API Key。",
    "提示词与安全：提示词版本收敛记录见 docs/PROMPTS.md，共 12 条；安全侧做了输入长度限制、注入短语拦截、手机号与证件号脱敏、引用白名单等处理，合同页面标注“非法律意见”。",
]
for t in sec31:
    anchor = add_body(anchor, t)

# 3.2 小标题
anchor = add_subhead(anchor, "3.2　项目总结")
sec32 = [
    "项目概述：悦居·全国租房平台是一个前后端分离的租房信息门户，面向全国 36 个城市，包含 22 个前台页面、79 个 REST 接口、21 张数据库表和 12 个后台管理模块；当前数据含 925 套房源、190 个小区、120 位经纪人、85 篇资讯、1776 条月度行情与 190 个周边 POI。",
    "技术架构：前端为原生 HTML5、CSS3 与 ES6，未使用 Vue、React、jQuery、Bootstrap 及外部 CDN；后端采用 Spring Boot 2.6.13、Java 17、MyBatis-Plus 3.5.2、MySQL 8、Redis 7 与 JWT，按 Controller→Service→Repository/Mapper→Model 分层；统一 Result/PageResult 返回、全局异常处理、Bean Validation 参数校验，后台操作写入 operation_log。",
    "需求达成：对照课程要求，页面数量、接口数量、后台实体 CRUD 与搜索分页、JS 交互与动画、登录态保持、密码加密与图形验证码、大模型实际调用、本地资源与提示词记录等均已落地，并配套接口文档、数据库文档、提示词记录、JS 效果说明与测试记录。",
    "不足与改进：演示数据为课程样本，不代表真实全量挂牌；地图为本地 POI 加直线距离估算，尚未接入第三方地图；合同审查为辅助工具，不构成法律意见。后续可接入真实地图服务、完善移动端适配并部署到公网。",
]
for t in sec32:
    anchor = add_body(anchor, t)

doc.save(str(OUT))
print("saved:", OUT)
print("size:", OUT.stat().st_size)
