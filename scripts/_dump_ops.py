# -*- coding: utf-8 -*-
import json
import os

d = json.load(open(os.path.join(os.environ["TEMP"], "api-docs.json"), encoding="utf-8"))
rows = []
for path, item in d["paths"].items():
    for m, op in item.items():
        if m not in ("get", "post", "put", "delete", "patch"):
            continue
        rows.append((op.get("tags", ["?"])[0], m.upper(), path, op.get("operationId", "")))
rows.sort()
for tag, m, path, oid in rows:
    print("%-20s %-6s %-46s %s" % (tag, m, path, oid))
print("合计", len(rows))