# -*- coding: utf-8 -*-
import sys
from docx import Document

src = r"E:\hight  page\大作业\docs\report_work\source.docx"
doc = Document(src)

print("=== BODY paragraphs (non-table) ===")
for i, p in enumerate(doc.paragraphs):
    t = p.text.strip()
    if t:
        print(i, "|", p.style.name, "|", repr(t[:60]))

print("\n=== TABLES ===")
for ti, tbl in enumerate(doc.tables):
    print(f"\n-- table {ti}: rows={len(tbl.rows)} cols={len(tbl.columns)}")
    for ri, row in enumerate(tbl.rows):
        cells = [c.text.replace("\n", "/") for c in row.cells]
        print(ri, cells)
