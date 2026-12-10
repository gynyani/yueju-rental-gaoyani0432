# -*- coding: utf-8 -*-
"""
把 yueju_rental 库导出成一份"打开就能看到表"的 Excel：
  - 第 1 张 sheet「目录」：21 张表的清单（表名 / 中文名 / 行数 / 字段列表）
  - 之后每张表一张 sheet：第 1 行字段名，下面逐行数据
样式：微软雅黑、浅蓝表头(D7E9F8)+深蓝字(245076)、浅灰细线(DFE4E8)、冻结表头、自动筛选。
"""
import datetime
import pymysql
from openpyxl import Workbook
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter

OUT = r"E:\hight  page\24001010432-高亚妮\数据库导出\24001010432-高亚妮-数据库表预览.xlsx"

DB = dict(host="127.0.0.1", port=3306, user="root", password="root",
          database="yueju_rental", charset="utf8mb4")

ORDER = [
    ("city", "城市字典表：城市编码、省份、区域、线级、经纬度、下辖区县、封面图、简介"),
    ("admin", "管理员账号表：后台登录账号、BCrypt 密码、真实姓名、手机号"),
    ("tenant_user", "租客用户表：注册账号、昵称、邮箱、手机号、头像、状态"),
    ("house_type", "房型字典表：整租/合租/公寓等房源类型"),
    ("community", "小区表：小区名称、所属城市与区县、均价、经纬度、建成年代"),
    ("agent", "经纪人表：姓名、所属门店、电话、评分、在租房源数"),
    ("poi", "周边配套兴趣点：地铁、商圈、医院、学校等，含经纬度与所属小区"),
    ("house", "房源主表：标题、户型、面积、楼层、朝向、装修、租金、押付方式、地铁、标签、封面图"),
    ("banner", "首页轮播图表：图片、跳转链接、排序、上下架状态"),
    ("article", "资讯文章表：标题、分类、作者、封面、正文、阅读量、发布时间"),
    ("market_stat", "城市租金行情表：按城市+区县+月份统计挂牌量、租金、成交量"),
    ("favorite", "房源收藏表：用户与房源的收藏关系"),
    ("viewing_appointment", "看房预约表：预约用户、房源、预约时间、状态"),
    ("rent_order", "租赁订单表：订单号、房源、租客、租期、金额、状态"),
    ("house_comment", "房源评论表：评分、评论内容、评论时间"),
    ("rental_demand", "找房需求表：预算区间、意向区域、户型、入住时间"),
    ("operation_log", "后台操作日志表：操作人、动作、目标对象、时间"),
    ("ai_run", "大模型调用记录表：场景、模型、提示词版本、token 消耗、耗时、状态"),
    ("ai_knowledge_chunk", "知识库切片表：文档来源、切片内容、向量化状态"),
    ("ai_contract_review", "合同审查结果表：合同文本、风险项、结论、耗时"),
    ("seed_meta", "种子数据标记表：初始化批次、数据版本、写入时间"),
]

HEAD_FILL = PatternFill("solid", fgColor="D7E9F8")
HEAD_FONT = Font(name="微软雅黑", size=10, bold=True, color="245076")
BODY_FONT = Font(name="微软雅黑", size=10, color="333333")
TITLE_FONT = Font(name="微软雅黑", size=15, bold=True, color="1F4E79")
SUB_FONT = Font(name="微软雅黑", size=9.5, color="6B7A88")
THIN = Side(style="thin", color="DFE4E8")
BORDER = Border(left=THIN, right=THIN, top=THIN, bottom=THIN)
HEAD_ALIGN = Alignment(horizontal="center", vertical="center", wrap_text=True)
BODY_ALIGN = Alignment(vertical="center")


def width_of(v):
    s = "" if v is None else str(v)
    w = 0
    for ch in s[:60]:
        w += 2 if ord(ch) > 127 else 1
    return w


def main():
    conn = pymysql.connect(**DB)
    cur = conn.cursor()

    meta = {}
    for name, desc in ORDER:
        cur.execute("SELECT COUNT(*) FROM `%s`" % name)
        rows = cur.fetchone()[0]
        cur.execute("SHOW COLUMNS FROM `%s`" % name)
        cols = [r[0] for r in cur.fetchall()]
        meta[name] = dict(desc=desc, rows=rows, cols=cols)

    total = sum(m["rows"] for m in meta.values())

    wb = Workbook()
    ws = wb.active
    ws.title = "目录"

    ws["A1"] = "悦居 · 全国租房平台　数据库表总览"
    ws["A1"].font = TITLE_FONT
    ws.row_dimensions[1].height = 30
    ws["A2"] = ("学号 24001010432　高亚妮　｜　数据库 yueju_rental　｜　MySQL 8.0.46 / utf8mb4　｜　"
                "共 %d 张表、%d 行数据　｜　导出日期 %s" % (len(ORDER), total, datetime.date.today().isoformat()))
    ws["A2"].font = SUB_FONT
    ws.row_dimensions[2].height = 20

    heads = ["序号", "表名", "表说明", "行数", "字段数", "字段列表"]
    hr = 4
    for i, h in enumerate(heads, 1):
        c = ws.cell(row=hr, column=i, value=h)
        c.fill, c.font, c.border, c.alignment = HEAD_FILL, HEAD_FONT, BORDER, HEAD_ALIGN
    ws.row_dimensions[hr].height = 24

    r = hr
    for i, (name, _) in enumerate(ORDER, 1):
        r += 1
        m = meta[name]
        vals = [i, name, m["desc"], m["rows"], len(m["cols"]), "、".join(m["cols"])]
        for j, v in enumerate(vals, 1):
            c = ws.cell(row=r, column=j, value=v)
            c.font, c.border = BODY_FONT, BORDER
            c.alignment = Alignment(vertical="center",
                                    horizontal="center" if j in (1, 4, 5) else "left",
                                    wrap_text=(j == 6))
        ws.row_dimensions[r].height = 30

    # 说明区
    note_r = r + 2
    notes = [
        "使用说明",
        "1. 本文件是数据库的“表数据预览”，每张表占一个工作表，用法与 Excel 表格一致，可直接筛选、排序、打印。",
        "2. 第 1 行为字段名（与建表语句字段一致），第 2 行起为真实数据，行数与左侧“目录”中的统计完全一致。",
        "3. 需要还原数据库时，请使用同目录下的 24001010432-高亚妮.sql（纯文本，可导入 MySQL 8.0）。",
        "4. 数据来源：项目实际运行库 yueju_rental，导出时间见上方副标题行的日期。",
    ]
    for k, t in enumerate(notes):
        c = ws.cell(row=note_r + k, column=1, value=t)
        c.font = Font(name="微软雅黑", size=10.5, bold=(k == 0), color="1F4E79" if k == 0 else "555555")

    for col, w in zip("ABCDEF", [6, 22, 46, 10, 8, 62]):
        ws.column_dimensions[col].width = w
    ws.freeze_panes = "A5"
    ws.auto_filter.ref = "A%d:F%d" % (hr, r)
    ws.sheet_view.showGridLines = False

    # 各表明细
    for name, _ in ORDER:
        m = meta[name]
        s = wb.create_sheet(name)
        cols = m["cols"]
        for j, col in enumerate(cols, 1):
            c = s.cell(row=1, column=j, value=col)
            c.fill, c.font, c.border, c.alignment = HEAD_FILL, HEAD_FONT, BORDER, HEAD_ALIGN
        s.row_dimensions[1].height = 22

        cur.execute("SELECT * FROM `%s`" % name)
        data = cur.fetchall()

        widths = [width_of(col) for col in cols]
        for i, row in enumerate(data, 2):
            for j, v in enumerate(row, 1):
                if isinstance(v, (bytes, bytearray)):
                    v = v.decode("utf-8", "replace")
                c = s.cell(row=i, column=j, value=v)
                c.font, c.border = BODY_FONT, BORDER
                c.alignment = BODY_ALIGN
                if isinstance(v, datetime.datetime):
                    c.number_format = "yyyy-mm-dd hh:mm:ss"
                elif isinstance(v, datetime.date):
                    c.number_format = "yyyy-mm-dd"
                elif isinstance(v, float):
                    c.number_format = "0.####"
                elif isinstance(v, int):
                    c.alignment = Alignment(vertical="center", horizontal="right")
                w = width_of(v)
                if w > widths[j - 1]:
                    widths[j - 1] = w

        for j, w in enumerate(widths, 1):
            s.column_dimensions[get_column_letter(j)].width = max(8, min(w + 2, 58))
        s.freeze_panes = "A2"
        if data:
            s.auto_filter.ref = "A1:%s%d" % (get_column_letter(len(cols)), len(data) + 1)
        s.sheet_view.showGridLines = False

    cur.close()
    conn.close()
    wb.save(OUT)
    print("已生成:", OUT)
    print("工作表数:", len(wb.sheetnames), "总数据行:", total)


if __name__ == "__main__":
    main()