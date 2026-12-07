# -*- coding: utf-8 -*-
"""打包课程提交包：单层英文目录，排除构建产物、依赖、密钥与中间文件。"""
import os
import sys
import zipfile
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

ROOT = Path(r"E:\hight  page\大作业")
OUT = Path(r"E:\hight  page\大作业\24001010432-高亚妮.zip")
TOP = "yueju-rental"

SKIP_DIRS = {".git", ".claude", "node_modules", "target", "logs", "uploads", "data",
             "emul", "report_work", "build", ".idea", "__pycache__", "_audit"}
SKIP_FILES = {".env"}
SKIP_SUFFIX = {".apk", ".idsig", ".mv.db", ".trace.db", ".log"}
# 安卓 assets 下的网页是 prepare-app-ui.py 由 web/ 生成的副本，源码包里不重复存放
SKIP_PATH_PARTS = ("android/app/src/main/assets/web",)


def keep(path: Path) -> bool:
    if path.name in SKIP_FILES or path.suffix in SKIP_SUFFIX:
        return False
    for part in path.parts:
        if part in SKIP_DIRS:
            return False
    posix = path.as_posix()
    for prefix in SKIP_PATH_PARTS:
        if posix.startswith(prefix):
            return False
    return True


count = 0
raw = 0
with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
    for folder, dirnames, filenames in os.walk(ROOT):
        base = Path(folder)
        dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS]
        for name in filenames:
            p = base / name
            rel = p.relative_to(ROOT)
            if not keep(rel):
                continue
            zf.write(p, f"{TOP}/{rel.as_posix()}")
            count += 1
            raw += p.stat().st_size

print(f"files: {count}, raw {raw/1048576:.1f} MB, zip {OUT.stat().st_size/1048576:.1f} MB")