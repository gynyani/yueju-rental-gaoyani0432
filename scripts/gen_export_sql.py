# -*- coding: utf-8 -*-
"""
生成"用记事本打开就能看表"的数据库导出文件。

与 mysqldump 原始导出的区别：
  1. 不含 /*!40101 ... */ 版本条件注释、不含 @OLD_* 会话变量还原；
  2. 不含 DROP TABLE IF EXISTS、不含 CREATE DATABASE / USE；
  3. 每条数据单独一行（--skip-extended-insert），记事本可直接读；
  4. 每张表前加中文表头（序号 / 表名 / 中文名 / 行数 / 字段列表）；
  5. 表顺序按 database.md 的依赖顺序排列，可自上而下直接还原。
仍然保持可直接导入 MySQL（SET NAMES utf8mb4 + CREATE TABLE + INSERT）。
"""
import re
import subprocess
import sys
from datetime import date

MYSQLDUMP = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe"
DB = "yueju_rental"
OUT = r"E:\hight  page\24001010432-高亚妮\数据库导出\24001010432-高亚妮.sql"
BAK = r"E:\hight  page\大作业\docs\sql\24001010432-高亚妮-mysqldump原始.sql"

ORDER = [
    ("city", "城市字典表"),
    ("admin", "管理员账号表"),
    ("tenant_user", "租客用户表"),
    ("house_type", "房型字典表"),
    ("community", "小区表"),
    ("agent", "经纪人表"),
    ("poi", "周边配套兴趣点表"),
    ("house", "房源主表"),
    ("banner", "首页轮播图表"),
    ("article", "资讯文章表"),
    ("market_stat", "城市租金行情统计表"),
    ("favorite", "房源收藏表"),
    ("viewing_appointment", "看房预约表"),
    ("rent_order", "租赁订单表"),
    ("house_comment", "房源评论表"),
    ("rental_demand", "找房需求表"),
    ("operation_log", "后台操作日志表"),
    ("ai_run", "大模型调用记录表"),
    ("ai_knowledge_chunk", "知识库切片表"),
    ("ai_contract_review", "合同审查结果表"),
    ("seed_meta", "种子数据标记表"),
]


def dump():
    cmd = [
        MYSQLDUMP, "-uroot", "-proot",
        "--default-character-set=utf8mb4",
        "--skip-add-drop-table",
        "--skip-add-locks",
        "--skip-disable-keys",
        "--skip-comments",
        "--skip-set-charset",
        "--skip-triggers",
        "--no-create-db",
        "--skip-extended-insert",
        DB,
    ]
    raw = subprocess.run(cmd, capture_output=True).stdout
    return raw.decode("utf-8")


def split_blocks(text):
    """按 CREATE TABLE `x` 切块，返回 {表名: 块文本}"""
    idx = [(m.start(), m.group(1)) for m in re.finditer(r"CREATE TABLE `(\w+)`", text)]
    blocks = {}
    for i, (pos, name) in enumerate(idx):
        end = idx[i + 1][0] if i + 1 < len(idx) else len(text)
        blocks[name] = clean(text[pos:end].rstrip() + "\n")
    return blocks


def clean(block):
    """去掉 mysqldump 每条语句前后的会话还原语句（依赖 @saved_* 变量，脱离 dump 头部会报错）"""
    out = []
    for line in block.splitlines():
        s = line.strip()
        if s.startswith("/*!") and s.endswith("*/;"):
            continue
        if s.startswith("SET character_set_client") or s.startswith("SET SQL_MODE"):
            continue
        out.append(line)
    return "\n".join(out).rstrip() + "\n"


def columns_of(block):
    head = block.split(") ENGINE", 1)[0]
    cols = re.findall(r"^\s{2}`(\w+)`\s", head, flags=re.M)
    return cols


def rows_of(block):
    return len(re.findall(r"^INSERT INTO ", block, flags=re.M))


def cols_width(s):
    """按中文占 2 列估算显示宽度，用于对齐"""
    return sum(2 if ord(c) > 127 else 1 for c in s)


def pad(s, width):
    return s + " " * max(1, width - cols_width(s))


def main():
    text = dump()
    blocks = split_blocks(text)

    missing = [n for n, _ in ORDER if n not in blocks]
    if missing:
        print("缺少表:", missing)
        sys.exit(1)

    counts = {n: rows_of(b) for n, b in blocks.items()}
    total = sum(counts.values())

    # 备份原始 dump（保持原样，放在仓库 docs/sql 下，不进提交目录）
    orig = subprocess.run(
        [MYSQLDUMP, "-uroot", "-proot", "--databases", DB,
         "--default-character-set=utf8mb4", "--single-transaction", "--routines",
         "--result-file=" + BAK.replace("\\", "/")],
        capture_output=True,
    )
    if orig.returncode != 0:
        print("备份原始 dump 失败:", orig.stderr.decode("utf-8", "ignore")[:400])
        sys.exit(1)

    L = []
    add = L.append
    add("-- " + "=" * 74)
    add("--  悦居 · 全国租房平台    数据库导出文件")
    add("--  学号：24001010432        姓名：高亚妮")
    add("--  数据库：yueju_rental      DBMS：MySQL 8.0.46      字符集：utf8mb4")
    add("--  导出日期：%s      表数量：21 张      数据总量：%d 行" % (date.today().isoformat(), total))
    add("-- " + "=" * 74)
    add("--  本文件是纯文本，用 记事本 / VS Code / Notepad++ 可直接打开查看。")
    add("--  每张表按 “表序号 → 中文表名 → 字段列表 → 建表语句 → 逐行数据” 排列，")
    add("--  每条记录单独占一行；不含删除表、建库、切换库等破坏性语句，只描述表与数据本身。")
    add("-- " + "-" * 74)
    add("--  表清单（已按外键依赖顺序排列，可自上而下依次执行还原）：")
    for i, (name, cn) in enumerate(ORDER, 1):
        add("--   %2d.  %s%s%6d 行" % (i, pad(name, 22), pad(cn, 22), counts[name]))
    add("-- " + "-" * 74)
    add("--  还原方式：MySQL 中新建一个空库，选中该库后执行本文件即可（无需关闭外键检查）。")
    add("-- " + "=" * 74)
    add("")
    add("SET NAMES utf8mb4;")
    add("")

    for i, (name, cn) in enumerate(ORDER, 1):
        block = blocks[name]
        cols = columns_of(block)
        add("-- " + "=" * 74)
        add("--  表 %d/21   %s（%s）   共 %d 行   字段数 %d" % (i, name, cn, counts[name], len(cols)))
        if cols:
            line = "、".join(cols)
            while len(line) > 66:
                cut = line.rfind("、", 0, 66)
                add("--    字段：" + line[:cut])
                line = line[cut + 1:]
            add("--    字段：" + line)
        add("-- " + "=" * 74)
        add(block)
        add("")

    add("-- " + "=" * 74)
    add("--  文件结束    共 21 张表、%d 行数据" % total)
    add("-- " + "=" * 74)

    with open(OUT, "w", encoding="utf-8", newline="\r\n") as f:
        f.write("\n".join(L))

    print("已生成:", OUT)
    print("总行数:", total)
    for name, _ in ORDER:
        print("  %-20s %6d" % (name, counts[name]))


if __name__ == "__main__":
    main()