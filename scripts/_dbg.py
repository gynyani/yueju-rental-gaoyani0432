# -*- coding: utf-8 -*-
import io
import subprocess

FILES = {
    "CityService": "server/src/main/java/com/yueju/service/CityService.java",
    "RedisCacheService": "server/src/main/java/com/yueju/service/RedisCacheService.java",
    "HouseSearchMapper": "server/src/main/java/com/yueju/mapper/HouseSearchMapper.java",
}

for name, rel in FILES.items():
    raw = subprocess.run(["git", "show", "HEAD:" + rel], cwd=r"E:\hight  page\大作业",
                         capture_output=True).stdout
    print("=== %s  bytes=%d  CRLF=%d  LF_only=%d  BOM=%s" % (
        name, len(raw), raw.count(b"\r\n"), raw.count(b"\n"), raw[:3] == b"\xef\xbb\xbf"))
    print("head:", raw[:40])