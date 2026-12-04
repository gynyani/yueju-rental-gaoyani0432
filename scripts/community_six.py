# -*- coding: utf-8 -*-
"""每个非大连城市补齐到 6 个小区；新增小区各挂 2 套本城房源，封面取自小区独立图池。"""
import os, json, subprocess, collections

ROOT = r"E:\hight  page\大作业"
DATA = os.path.join(ROOT, "server", "src", "main", "resources", "data")
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
TARGET = 6

def q(sql):
    return subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", sql],
                          capture_output=True, text=True, encoding="utf-8").stdout

def read_lines(name):
    return [l.strip() for l in open(os.path.join(DATA, name), encoding="utf-8") if l.strip()]

cities = {c["code"]: c for c in json.load(open(os.path.join(DATA, "cities.json"), encoding="utf-8"))}
pool = read_lines("community-images.txt")

rows = q("USE yueju_rental; SELECT id, city_code, name, district, area, metro_line, metro_station, "
         "avg_unit_price, rent_avg, lat, lng FROM community ORDER BY city_code, id;").strip().splitlines()
by_city = collections.defaultdict(list)
for r in rows:
    vals = r.split("\t")
    by_city[vals[1]].append(dict(zip(
        ["id", "code", "name", "district", "area", "metro_line", "metro_station",
         "avg_unit_price", "rent_avg", "lat", "lng"], vals)))

sql = ["USE yueju_rental;", "START TRANSACTION;"]
pool_idx = 0
added = 0
for code, meta in cities.items():
    if code == "dalian":
        continue
    exist = by_city.get(code, [])
    need = TARGET - len(exist)
    if need <= 0:
        continue
    tpl = exist[0] if exist else None
    landmarks = meta.get("landmarks") or [meta["name"]]
    districts = meta.get("districts") or ["城阳区"]
    suffix = ["花园", "家园", "公寓", "新村", "公寓", "新村"]
    for k in range(need):
        i = len(exist) + k
        landmark = landmarks[i % len(landmarks)]
        district = districts[i % len(districts)]
        name = f"{meta['name']}·{landmark}{suffix[i % len(suffix)]}"
        cover = "assets/images/" + pool[pool_idx % len(pool)]
        pool_idx += 1
        year = 2006 + (i % 12)
        building = 8 + i * 2
        household = 860 + i * 460
        green = 26 + i * 3
        parking = 18 + i * 5
        fee = round(2.3 + i * 0.4, 1)
        avg_price = int(tpl["avg_unit_price"]) if tpl else meta["rentBase"] * 8
        rent_avg = int(tpl["rent_avg"]) if tpl else meta["rentBase"]
        metro_line = f"地铁{1 + i % 4}号线"
        metro_station = f"{landmark}站"
        metro_dist = 320 + i * 160
        address = f"{district}{landmark}路{18 + i * 7}号"
        intro = f"{name}位于{district}，建成于{year}年前后，小区内有便利店和快递柜，步行可到{landmark}商圈。"
        lat = round(float(meta["lat"]) + i * 0.006, 6)
        lng = round(float(meta["lng"]) + i * 0.005, 6)
        sql.append(
            "INSERT INTO community (name,city_code,district,area,address,build_year,building_count,"
            "household_count,green_rate,parking_rate,property_fee,developer,property_company,"
            "avg_unit_price,rent_avg,metro_line,metro_station,metro_distance,tags,cover_img,intro,lat,lng,status) "
            f"VALUES ('{name}','{code}','{district}','{district}','{address}',{year},{building},{household},"
            f"{green},{parking},{fee},'{meta['name']}城建','{meta['name']}物业服务',{avg_price},{rent_avg},"
            f"'{metro_line}','{metro_station}',{metro_dist},'近地铁,成熟社区,生活便利','{cover}','{intro}',{lat},{lng},1);")
        added += 1

# 给新增小区各挂 2 套本城房源（取本城尚未归属新小区的房子）
for code in cities:
    if code == "dalian":
        continue
    new_ids = q(f"USE yueju_rental; SELECT id FROM community WHERE city_code='{code}' "
                 f"AND id NOT IN (SELECT community_id FROM house WHERE community_id IS NOT NULL) ORDER BY id;").strip().splitlines()
    houses = q(f"USE yueju_rental; SELECT id FROM house WHERE city_code='{code}' "
               f"AND community_id IN (SELECT id FROM community WHERE city_code='{code}') ORDER BY id;").strip().splitlines()
    h_idx = 0
    for cid in new_ids:
        for _ in range(2):
            if h_idx < len(houses):
                sql.append(f"UPDATE house SET community_id={cid} WHERE id={houses[h_idx]};")
                h_idx += 1

sql.append("COMMIT;")
out = os.path.join(ROOT, "scripts", "_audit", "community-six.sql")
os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, "w", encoding="utf-8").write("\n".join(sql) + "\n")
print(f"新增小区 {added} 个；SQL -> {out}")
