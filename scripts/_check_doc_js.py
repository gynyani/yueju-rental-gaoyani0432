# -*- coding: utf-8 -*-
import io
import os
import re

html = io.open(r"E:\hight  page\大作业\server\src\main\resources\static\doc\index.html", encoding="utf-8").read()
blocks = re.findall(r"<script>(.*?)</script>", html, re.S)
print("script 块数量:", len(blocks))
js = "\n".join(blocks)
p = os.path.join(os.environ["TEMP"], "doc_check.js")
io.open(p, "w", encoding="utf-8", newline="\n").write(js)
print("已写出", p, len(js), "字符")