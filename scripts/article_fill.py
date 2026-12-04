# -*- coding: utf-8 -*-
"""为非大连城市补齐六个资讯分类（租房指南/区域测评/避坑手册/政策流程/通勤参考/市场行情）。
每城每分类一篇，封面取资讯独立图池；已存在该分类文章的城市跳过，可重复执行。
"""
import os, json, subprocess, collections, datetime

ROOT = r"E:\hight  page\大作业"
DATA = os.path.join(ROOT, "server", "src", "main", "resources", "data")
MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

def q(sql):
    return subprocess.run([MYSQL, "-uroot", "-proot", "-N", "-e", "USE yueju_rental; " + sql],
                          capture_output=True, text=True, encoding="utf-8").stdout

def esc(s):
    return str(s).replace("'", "''")

cities = json.load(open(os.path.join(DATA, "cities.json"), encoding="utf-8"))
pool = [l.strip() for l in open(os.path.join(DATA, "article-images.txt"), encoding="utf-8") if l.strip()]

# 已有文章：city_code -> set(category)
existing = collections.defaultdict(set)
for line in q("SELECT city_code, category FROM article;").strip().splitlines():
    if line:
        code, cat = line.split("\t")
        existing[code].add(cat)

CATEGORIES = ["租房指南", "区域测评", "避坑手册", "政策流程", "通勤参考", "市场行情"]

def build(city, cat):
    d = city["name"]
    ds = city.get("districts") or [d + "城区"]
    ls = city.get("landmarks") or [d + "商圈"]
    a0, a1, a2 = ds[0], ds[1 % len(ds)], ds[2 % len(ds)]
    l0, l1 = ls[0], ls[1 % len(ls)]
    rent = city.get("rentBase", 3000)
    if cat == "租房指南":
        title = f"{d}租房预算指南：{rent} 元/月能租到什么"
        summary = f"以 {d} 在租样本拆解一居、两居租金梯度，给出预算有限时的替代板块。"
        content = (
            f"在{d}，{rent} 元/月是主流两居的起点。按近期在租样本，{a0}与{a1}的一居集中在 "
            f"{rent-500}–{rent+100} 元，两居集中在 {rent+200}–{rent+900} 元，面积每增加 20 ㎡，"
            "租金大致上浮 400–700 元，装修与地铁距离带来的差价往往更大。\n\n"
            f"预算偏紧时，可以把范围放到{a2}或更远的地铁沿线，用房龄换租金；预算宽裕再要求电梯、"
            "南向与近地铁同时满足，并留意物业费与取暖费是否另计。\n\n"
            "看房先确认押付方式和费用清单。平台在租房源里约六成是押一付三，月付房源多集中在公寓与"
            "青年社区；现金流紧张时优先看标注“月付”的房源，不要先签年付再转租。")
        tags = f"{d},预算,一居,两居"
    elif cat == "区域测评":
        title = f"{d}板块测评：{a0}、{a1}、{a2} 怎么选"
        summary = f"把 {d} 三个典型板块放在一起比较租金、房龄、通勤与生活配套。"
        content = (
            f"{a0}是{d}最成熟的板块之一，商业与公交密集，房龄偏老但生活半径短；{a1}更偏居住，"
            f"社区规模大、物业稳定，适合一家人；{a2}房龄相对新，租金也更高，愿意为品质多付 "
            "300–500 元的人可以优先看。\n\n"
            f"从在租结构看，{a0}的一居占比最高，适合单人通勤；{a1}的两居与三居更多，合租与家庭"
            "需求都能覆盖。三个板块到地铁站的距离多在 300–900 米，真正拉开体验的是小区门禁、电梯与停车。\n\n"
            "选择顺序按“通勤地点 → 预算 → 房龄”排：上班地点固定后优先看地铁沿线；预算固定就先看"
            "房龄较长的成熟社区；对装修有要求，再把范围缩到次新小区。")
        tags = f"{d},板块,通勤,租金"
    elif cat == "避坑手册":
        title = f"{d}看房避坑：这 5 个细节比装修更重要"
        summary = "从隔音、采光、电梯、费用到合同条款，给出可当场验证的检查顺序。"
        content = (
            "第一，隔音。白天看房容易忽略楼上与走廊噪音，尽量在晚上七点后再去一次，关窗听五分钟。"
            "第二，采光。南向不等于有光，注意楼间距与遮挡，冬季下午三点最能暴露问题。第三，电梯与"
            "楼层，不少老小区是 6–7 层无电梯，带行李或常搬东西要提前确认。\n\n"
            "第四，费用。问清物业费、取暖费、网络与保洁是否包含在租金里，押金退还条件要写进合同；"
            "“押一付三”之外再收服务费的，要让对方列出明细。第五，合同主体。核对房东身份证与房产证，"
            "二房东要看到原合同里的转租授权。\n\n"
            f"{d}地铁沿线房源流动性高，看到合适的不要只靠线上沟通，预约看房后再做决定；平台上的"
            "预约记录与订单会保留，后续出现纠纷也有据可查。")
        tags = f"{d},避坑,合同,费用"
    elif cat == "政策流程":
        title = f"{d}签约与备案：从定金到入住的 6 个节点"
        summary = "把定金、合同、付款、交接、备案与入住拆成六个节点，每个节点都给出要留存的材料。"
        content = (
            "节点一，定金。确认租金、押付方式与起租日后再付定金，收据写明房源地址、金额与违约处理。"
            "节点二，合同。逐条核对租期、租金、押金、维修责任、提前解约与转租条款，空白处划线。\n\n"
            "节点三，付款。尽量走可留痕的转账，备注“房源地址+月份租金”；不要用现金替房东垫付其他"
            "费用。节点四，交接。水电气读数、家电清单、钥匙数量当面记录，拍照留存。\n\n"
            "节点五，备案。承租人可要求房东配合办理房屋租赁登记备案；涉及居住证、子女入学与公积金"
            "提取时，备案记录是关键材料。节点六，入住。七天内再次核对水电扣费与网络开通情况，发现"
            "不符及时书面提出。")
        tags = f"{d},签约,备案,押金"
    elif cat == "通勤参考":
        title = f"住在{a0}，到{l0}与{l1}要多久"
        summary = f"用地铁与公交两条路径估算 {d} 到两个就业中心的通勤时间，并给出换乘更少的居住选择。"
        content = (
            f"{a0}到{l0}：沿地铁换乘公交或骑行，门到门大约 35–55 分钟，早高峰多留 15 分钟；"
            f"到{l1}通常 25–40 分钟，北部板块需要一次换乘。\n\n"
            "如果每周到岗五天，建议把通勤控制在 45 分钟以内。靠近地铁的板块换乘次数少；租金更低的"
            "板块，通勤通常要多 15–20 分钟。\n\n"
            "看房时不要只看地图直线距离，打开地图测一次早晚高峰的实际用时；房源详情里的地铁距离是"
            "步行距离，可以与通勤时间一起作为判断依据。")
        tags = f"{d},通勤,地铁,{l0}"
    else:  # 市场行情
        title = f"{d}租金行情：近 12 个月走势与在租结构"
        summary = f"复盘 {d} 近 12 个月的租金与挂牌量变化，解释涨跌背后的房源结构原因。"
        content = (
            f"近 12 个月，{d}住宅租金整体在 {rent-300}–{rent+600} 元/月之间波动，涨跌幅控制在个位数。"
            f"新增挂牌集中在{a0}与{a1}，改善型房源占比上升，拉高了套均租金，但同户型单价并没有明显上涨。\n\n"
            "从在租结构看，一居约占三成、两居约四成、三居及以上约三成；地铁 500 米内的房源平均比"
            "同板块远地铁房源贵 200–400 元。\n\n"
            "对租客的启示：避开毕业季与春节后两个高峰，议价空间通常更大；把房源信息看完整、及时"
            "回复预约，比单纯比价更有效。")
        tags = f"{d},行情,租金,走势"
    return title, summary, content, tags

sql = ["USE yueju_rental;", "START TRANSACTION;"]
added = 0
pool_idx = 0
base_date = datetime.date(2026, 9, 10)
for city in cities:
    code = city["code"]
    if code == "dalian":
        continue
    for i, cat in enumerate(CATEGORIES):
        if cat in existing.get(code, set()):
            continue
        title, summary, content, tags = build(city, cat)
        cover = "assets/images/listings/" + pool[pool_idx % len(pool)]
        pool_idx += 1
        views = 180 + (abs(hash(code + cat)) % 800)
        pub = base_date + datetime.timedelta(days=(i * 9 + len(code) % 20))
        sql.append(
            "INSERT INTO article (title,category,city_code,cover_img,summary,content,author,views,tags,publish_time,status) "
            f"VALUES ('{esc(title)}','{cat}','{code}','{cover}','{esc(summary)}','{esc(content)}',"
            f"'悦居研究院',{views},'{esc(tags)}','{pub.isoformat()}',1);")
        added += 1
sql.append("COMMIT;")

out = os.path.join(ROOT, "scripts", "_audit", "article-fill.sql")
os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, "w", encoding="utf-8").write("\n".join(sql) + "\n")
print(f"新增文章 {added} 篇；SQL -> {out}")
