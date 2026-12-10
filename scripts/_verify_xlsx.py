# -*- coding: utf-8 -*-
import os
import openpyxl

folder = r"E:\hight  page\24001010432-高亚妮\数据库导出"
path = os.path.join(folder, "24001010432-高亚妮-数据库表预览.xlsx")
print("大小 MB:", round(os.path.getsize(path) / 1024 / 1024, 2))

wb = openpyxl.load_workbook(path, read_only=True)
print("sheet 数:", len(wb.sheetnames))
print("sheet 列表:", wb.sheetnames)

ws = wb["目录"]
for r in ws.iter_rows(min_row=4, max_row=9, max_col=6, values_only=True):
    print(r)

h = wb["house"]
rows = list(h.iter_rows(min_row=1, max_row=3, max_col=8, values_only=True))
for r in rows:
    print(r)

print("house 行数(含表头):", h.max_row, "列数:", h.max_column)
wb.close()