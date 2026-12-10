# -*- coding: utf-8 -*-
import json
import os

p = os.path.join(os.environ["TEMP"], "api-docs.json")
d = json.load(open(p, encoding="utf-8"))
paths = d.get("paths", {})
print("path 总数:", len(paths))
ops = 0
for path, item in paths.items():
    for m in item:
        ops += 1
print("接口总数:", ops)
print("tags:", [t.get("name") for t in d.get("tags", [])][:20])
k = list(paths)[0]
print("\n示例 path:", k)
print(json.dumps(paths[k], ensure_ascii=False, indent=1)[:1200])