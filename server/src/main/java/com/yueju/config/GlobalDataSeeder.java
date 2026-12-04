/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 全国数据自举：36 城、925 套在租房源（大连 50 套，其余城市各 25 套）、
 * 190 个小区、120 位经纪人、85 篇城市资讯、1728 条行情与 144 个 POI。
 * 封面图数量少于房源数：每城前几套分到一张独立封面（不复用）并设为推荐，其余房源封面为空，
 * 前端显示“暂无封面图”占位。所有房源的图集都追加厨房、卫生间、卧室、洗衣机、冰箱配套图，
 * 配套图来自图池，按房源序号错位组合。
 * 仅执行一次，seed_meta 记录 global-v12；分城市判断可避免半途失败后重复插入。
 */
package com.yueju.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.util.JdbcKeyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@Order(3)
public class GlobalDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GlobalDataSeeder.class);
    private static final String SEED_KEY = "global-v12";
    private static final int DALIAN_TARGET = 50;
    private static final int CITY_TARGET = 25;
    private static final int DALIAN_PHOTOS = 6;
    private static final int CITY_PHOTOS = 6;
    private static final int FEATURED_PER_CITY = 6;
    /** 配套图只保留卧室；厨房、卫生间、冰箱图不再进入房源图集，封面以客厅图为主。 */
    private static final String[] DETAIL_ORDER = {"bedroom"};
    private static final String[] COMMUNITY_SUFFIX = {"花园", "家园", "公寓", "新村"};
    private static final String[] LAYOUTS = {"一室一厅", "两室一厅", "两室两厅", "三室两厅", "合租主卧"};
    private static final String[] ORIENTATIONS = {"南", "南北", "东南", "西南", "东", "北"};
    private static final String[] DECORATIONS = {"精装", "简装", "豪装", "中等装修"};
    private static final String[] SURNAMES = {"王", "李", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗"};
    private static final String[] GIVEN_NAMES = {"晨", "宇", "琳", "博", "悦", "琪", "航", "宁", "嘉", "然",
            "佳", "琪", "文", "涛", "敏", "静", "磊", "洋", "丹", "超"};

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private Map<String, List<String>> detailPools = new LinkedHashMap<>();
    private int globalHouseIndex = 0;
    /** 封面图池：living 为客厅类封面，bedroom 为合租主卧封面；文件名 cover-NNNN 中 (NNNN-1)%5==4 为卧室。 */
    private final java.util.ArrayDeque<String> livingCovers = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<String> bedroomCovers = new java.util.ArrayDeque<>();
    /** 客厅图复用池：作为图集第二张配套图，保证无封面房源兜底也是客厅画面。 */
    private final List<String> livingGallery = new ArrayList<>();
    private int coverCount = 0;
    /** 小区 / 资讯独立图池，与房源封面分开分配，避免跨板块撞图。 */
    private List<String> communityCovers = new ArrayList<>();
    private List<String> articleCovers = new ArrayList<>();
    private int communityIndex = 0;
    private int articleIndex = 0;

    public GlobalDataSeeder(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long seeded = jdbc.queryForObject("SELECT COUNT(1) FROM seed_meta WHERE seed_key = ?", Long.class, SEED_KEY);
        if (seeded != null && seeded > 0) {
            return;
        }
        long begin = System.currentTimeMillis();
        List<Map<String, Object>> cities = readCities();
        List<String> images = readLines("data/room-images.txt");
        detailPools = readDetailPools();
        communityCovers = readLines("data/community-images.txt");
        articleCovers = readLines("data/article-images.txt");
        globalHouseIndex = 0;
        if (cities.isEmpty() || images.isEmpty()) {
            log.warn("全国种子文件缺失：cities.json 或 room-images.txt 为空，跳过全国数据自举");
            return;
        }
        livingCovers.clear();
        bedroomCovers.clear();
        livingGallery.clear();
        coverCount = 0;
        for (String image : images) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("cover-(\\d+)").matcher(image);
            if (m.find() && (Integer.parseInt(m.group(1)) - 1) % 5 == 4) {
                bedroomCovers.add(image);
            } else {
                livingCovers.add(image);
                livingGallery.add(image);
            }
        }
        for (Map<String, Object> city : cities) {
            ensureCity(city);
        }
        jdbc.update("UPDATE house SET city_code = 'dalian' WHERE city_code IS NULL");
        jdbc.update("UPDATE community SET city_code = 'dalian' WHERE city_code IS NULL");
        jdbc.update("UPDATE agent SET city_code = 'dalian' WHERE city_code IS NULL");
        jdbc.update("UPDATE article SET city_code = 'dalian' WHERE city_code IS NULL");
        jdbc.update("UPDATE poi SET city_code = 'dalian' WHERE city_code IS NULL");
        jdbc.update("UPDATE market_stat SET city_code = 'dalian' WHERE city_code IS NULL");

        // 重建房源：旧演示房源使用 house-01..16 复用图，不能进入全国版本。
        jdbc.update("DELETE FROM favorite");
        jdbc.update("DELETE FROM viewing_appointment");
        jdbc.update("DELETE FROM rent_order");
        jdbc.update("DELETE FROM house_comment");
        jdbc.update("DELETE FROM house");

        int houseTotal = 0;
        for (Map<String, Object> city : cities) {
            String code = str(city, "code");
            int target = "dalian".equals(code) ? DALIAN_TARGET : CITY_TARGET;
            seedDalianMarketIfEmpty(city);
            seedCity(city, target, "dalian".equals(code) ? DALIAN_PHOTOS : CITY_PHOTOS);
            houseTotal += target;
        }

        int updated = jdbc.update("UPDATE seed_meta SET applied_time = CURRENT_TIMESTAMP WHERE seed_key = ?", SEED_KEY);
        if (updated == 0) {
            jdbc.update("INSERT INTO seed_meta (seed_key) VALUES (?)", SEED_KEY);
        }
        seedUserActivity();
        log.info("全国数据自举完成：{} 城，{} 套房源，唯一封面 {} 张，用时 {} ms",
                cities.size(), houseTotal, coverCount, System.currentTimeMillis() - begin);
    }

    private void seedUserActivity() {
        List<Long> houses = jdbc.queryForList(
                "SELECT id FROM house WHERE city_code = 'dalian' ORDER BY id LIMIT 50", Long.class);
        if (houses.size() < 10) {
            return;
        }
        String[] comments = {
                "看房那天下午光线很好，客厅比照片还通透。楼下走到地铁大约十分钟，沿途有菜市场和便利店。",
                "房子收拾得干净，家电都能正常使用。老小区隔音一般，晚上开窗能听到一点车声，睡眠浅的人要留意。",
                "房东回复很快，预约看房没有迟到。厨房台面偏小，两个人同时做饭会挤，一个人住完全够。",
                "小区生活气息很浓，快递和外卖都方便。租金在这个板块算中等，适合在软件园上班的人。",
                "采光比同楼层房源好，下午四点屋里还很亮。停车位要排队，开车通勤的话需要提前问物业。",
                "签约前把水电燃气读数拍下来了，交接比较顺利。周边早餐店多，早上出门不用绕路。"
        };
        for (int i = 0; i < houses.size(); i++) {
            jdbc.update("INSERT INTO favorite (user_id, house_id, create_time) VALUES (?,?,?)",
                    1 + i % 3, houses.get(i),
                    new java.sql.Timestamp(System.currentTimeMillis() - i * 3600000L));
        }
        for (int i = 0; i < houses.size(); i++) {
            jdbc.update("INSERT INTO house_comment (user_id, house_id, content, score, is_show, create_time) VALUES (?,?,?,?,1,?)",
                    1 + (i + 1) % 3, houses.get(i), comments[i % comments.length], 4 + (i % 2),
                    new java.sql.Timestamp(System.currentTimeMillis() - i * 7200000L));
        }
        for (int i = 0; i < houses.size(); i++) {
            int rent = jdbc.queryForObject("SELECT monthly_rent FROM house WHERE id = ?", Integer.class, houses.get(i));
            int months = i % 3 == 0 ? 12 : (i % 3 == 1 ? 6 : 3);
            int deposit = i % 4 == 0 ? rent * 2 : rent;
            jdbc.update("INSERT INTO rent_order (order_no,user_id,house_id,start_date,months,monthly_rent,deposit_amount,"
                            + "total_amount,status,remark,create_time,update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    "YJ20261127" + (1000 + i), 1 + i % 3, houses.get(i),
                    java.sql.Date.valueOf(LocalDate.of(2026, 12, 1).plusDays(i % 15)),
                    months, rent, deposit, rent * months + deposit,
                    1 + i % 3, "演示订单：预约后转入租约",
                    new java.sql.Timestamp(System.currentTimeMillis() - i * 21600000L),
                    new java.sql.Timestamp(System.currentTimeMillis() - i * 21600000L));
        }
        String[] slots = {"10:00-11:00", "14:00-15:00", "16:00-17:00", "19:00-20:00"};
        for (int i = 0; i < houses.size(); i++) {
            jdbc.update("INSERT INTO viewing_appointment (user_id,house_id,name,phone,visit_date,time_slot,status,remark,create_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?)",
                    1 + i % 3, houses.get(i), "高亚妮", "13800000001",
                    java.sql.Date.valueOf(LocalDate.of(2026, 12, 1).plusDays(i % 20)),
                    slots[i % slots.length], 1 + i % 3,
                    "演示预约：请提前十分钟到小区门口",
                    new java.sql.Timestamp(System.currentTimeMillis() - i * 5400000L));
        }
    }

    private List<Map<String, Object>> readCities() {
        try {
            return objectMapper.readValue(new ClassPathResource("data/cities.json").getInputStream(),
                    new TypeReference<List<Map<String, Object>>>() { });
        } catch (Exception ex) {
            log.warn("读取 cities.json 失败: {}", ex.getMessage());
            return new ArrayList<>();
        }
    }

    private Map<String, List<String>> readDetailPools() {
        Map<String, List<String>> pools = new LinkedHashMap<>();
        for (String line : readLines("data/detail-images.txt")) {
            int slash = line.indexOf('/');
            if (slash > 0) {
                pools.computeIfAbsent(line.substring(0, slash), k -> new ArrayList<>()).add(line);
            }
        }
        return pools;
    }

    /** 封面 + 卧室配套图 + 一张客厅复用图；不再放入厨房、卫生间、冰箱图。 */
    private String galleryFor(String cover, int g) {
        StringBuilder sb = new StringBuilder(cover == null ? "" : cover);
        for (int k = 0; k < DETAIL_ORDER.length; k++) {
            List<String> pool = detailPools.get(DETAIL_ORDER[k]);
            if (pool == null || pool.isEmpty()) {
                continue;
            }
            sb.append(sb.length() == 0 ? "" : ",").append("assets/images/details/").append(pool.get((g * coprime(GALLERY_STEP[k], pool.size()) + k * 17) % pool.size()));
        }
        if (!livingGallery.isEmpty()) {
            String living = "assets/images/" + livingGallery.get((g * coprime(7, livingGallery.size())) % livingGallery.size());
            if (cover == null || !living.equals(cover)) {
                sb.append(sb.length() == 0 ? "" : ",").append(living);
            }
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    /** 小区封面：独立图池轮转，同一列表页内不重复，也不复用房源封面。 */
    private String nextCommunityCover() {
        if (communityCovers.isEmpty()) return null;
        return "assets/images/" + communityCovers.get(communityIndex++ % communityCovers.size());
    }

    /** 资讯封面：独立图池轮转，避免区县占位图被一篇篇重复使用。 */
    private String nextArticleCover() {
        if (articleCovers.isEmpty()) return null;
        return "assets/images/listings/" + articleCovers.get(articleIndex++ % articleCovers.size());
    }

    /** 为每个城市补齐六个资讯分类：指南、测评、避坑、流程、通勤、行情；已有分类不重复插入。 */
    private void seedGuideArticles(String code, String name, List<String> districts,
                                   List<String> landmarks, int rentBase) {
        String[] cats = {"租房指南", "区域测评", "避坑手册", "政策流程", "通勤参考", "市场行情"};
        String a0 = districts.get(0);
        String a1 = districts.get(1 % districts.size());
        String a2 = districts.get(2 % districts.size());
        String l0 = landmarks.get(0);
        String l1 = landmarks.get(1 % landmarks.size());
        for (int i = 0; i < cats.length; i++) {
            String cat = cats[i];
            Long exists = jdbc.queryForObject(
                    "SELECT COUNT(1) FROM article WHERE city_code = ? AND category = ?", Long.class, code, cat);
            if (exists != null && exists > 0) continue;

            String title, summary, content, tags;
            switch (cat) {
                case "区域测评":
                    title = name + "板块测评：" + a0 + "、" + a1 + "、" + a2 + " 怎么选";
                    summary = "把 " + name + " 三个典型板块放在一起比较租金、房龄、通勤与生活配套。";
                    content = a0 + "是" + name + "最成熟的板块之一，商业与公交密集，房龄偏老但生活半径短；"
                            + a1 + "更偏居住，社区规模大、物业稳定，适合一家人；" + a2 + "房龄相对新，"
                            + "租金也更高，愿意为品质多付 300–500 元的人可以优先看。\n\n"
                            + "从在租结构看，" + a0 + "的一居占比最高，适合单人通勤；" + a1
                            + "的两居与三居更多，合租与家庭需求都能覆盖。三个板块到地铁站的距离多在 300–900 米，"
                            + "真正拉开体验的是小区门禁、电梯与停车。\n\n"
                            + "选择顺序按“通勤地点 → 预算 → 房龄”排：上班地点固定后优先看地铁沿线；预算固定就先看"
                            + "房龄较长的成熟社区；对装修有要求，再把范围缩到次新小区。";
                    tags = name + ",板块,通勤,租金";
                    break;
                case "避坑手册":
                    title = name + "看房避坑：这 5 个细节比装修更重要";
                    summary = "从隔音、采光、电梯、费用到合同条款，给出可当场验证的检查顺序。";
                    content = "第一，隔音。白天看房容易忽略楼上与走廊噪音，尽量在晚上七点后再去一次，关窗听五分钟。"
                            + "第二，采光。南向不等于有光，注意楼间距与遮挡，冬季下午三点最能暴露问题。第三，电梯与"
                            + "楼层，不少老小区是 6–7 层无电梯，带行李或常搬东西要提前确认。\n\n"
                            + "第四，费用。问清物业费、取暖费、网络与保洁是否包含在租金里，押金退还条件要写进合同；"
                            + "“押一付三”之外再收服务费的，要让对方列出明细。第五，合同主体。核对房东身份证与房产证，"
                            + "二房东要看到原合同里的转租授权。\n\n"
                            + name + "地铁沿线房源流动性高，看到合适的不要只靠线上沟通，预约看房后再做决定；平台上的"
                            + "预约记录与订单会保留，后续出现纠纷也有据可查。";
                    tags = name + ",避坑,合同,费用";
                    break;
                case "政策流程":
                    title = name + "签约与备案：从定金到入住的 6 个节点";
                    summary = "把定金、合同、付款、交接、备案与入住拆成六个节点，每个节点都给出要留存的材料。";
                    content = "节点一，定金。确认租金、押付方式与起租日后再付定金，收据写明房源地址、金额与违约处理。"
                            + "节点二，合同。逐条核对租期、租金、押金、维修责任、提前解约与转租条款，空白处划线。\n\n"
                            + "节点三，付款。尽量走可留痕的转账，备注“房源地址+月份租金”；不要用现金替房东垫付其他"
                            + "费用。节点四，交接。水电气读数、家电清单、钥匙数量当面记录，拍照留存。\n\n"
                            + "节点五，备案。承租人可要求房东配合办理房屋租赁登记备案；涉及居住证、子女入学与公积金"
                            + "提取时，备案记录是关键材料。节点六，入住。七天内再次核对水电扣费与网络开通情况，发现"
                            + "不符及时书面提出。";
                    tags = name + ",签约,备案,押金";
                    break;
                case "通勤参考":
                    title = "住在" + a0 + "，到" + l0 + "与" + l1 + "要多久";
                    summary = "用地铁与公交两条路径估算 " + name + " 到两个就业中心的通勤时间，并给出换乘更少的居住选择。";
                    content = a0 + "到" + l0 + "：沿地铁换乘公交或骑行，门到门大约 35–55 分钟，早高峰多留 15 分钟；"
                            + "到" + l1 + "通常 25–40 分钟，北部板块需要一次换乘。\n\n"
                            + "如果每周到岗五天，建议把通勤控制在 45 分钟以内。靠近地铁的板块换乘次数少；租金更低的"
                            + "板块，通勤通常要多 15–20 分钟。\n\n"
                            + "看房时不要只看地图直线距离，打开地图测一次早晚高峰的实际用时；房源详情里的地铁距离是"
                            + "步行距离，可以与通勤时间一起作为判断依据。";
                    tags = name + ",通勤,地铁," + l0;
                    break;
                case "市场行情":
                    title = name + "租金行情：近 12 个月走势与在租结构";
                    summary = "复盘 " + name + " 近 12 个月的租金与挂牌量变化，解释涨跌背后的房源结构原因。";
                    content = "近 12 个月，" + name + "住宅租金整体在 " + (rentBase - 300) + "–" + (rentBase + 600)
                            + " 元/月之间波动，涨跌幅控制在个位数。新增挂牌集中在" + a0 + "与" + a1
                            + "，改善型房源占比上升，拉高了套均租金，但同户型单价并没有明显上涨。\n\n"
                            + "从在租结构看，一居约占三成、两居约四成、三居及以上约三成；地铁 500 米内的房源平均比"
                            + "同板块远地铁房源贵 200–400 元。\n\n"
                            + "对租客的启示：避开毕业季与春节后两个高峰，议价空间通常更大；把房源信息看完整、及时"
                            + "回复预约，比单纯比价更有效。";
                    tags = name + ",行情,租金,走势";
                    break;
                default:
                    title = name + "租房预算指南：" + rentBase + " 元/月能租到什么";
                    summary = "以 " + name + " 在租样本拆解一居、两居租金梯度，给出预算有限时的替代板块。";
                    content = "在" + name + "，" + rentBase + " 元/月是主流两居的起点。按近期在租样本，" + a0 + "与" + a1
                            + "的一居集中在 " + (rentBase - 500) + "–" + (rentBase + 100) + " 元，两居集中在 "
                            + (rentBase + 200) + "–" + (rentBase + 900)
                            + " 元，面积每增加 20 ㎡，租金大致上浮 400–700 元，装修与地铁距离带来的差价往往更大。\n\n"
                            + "预算偏紧时，可以把范围放到" + a2 + "或更远的地铁沿线，用房龄换租金；预算宽裕再要求电梯、"
                            + "南向与近地铁同时满足，并留意物业费与取暖费是否另计。\n\n"
                            + "看房先确认押付方式和费用清单。平台在租房源里约六成是押一付三，月付房源多集中在公寓与"
                            + "青年社区；现金流紧张时优先看标注“月付”的房源，不要先签年付再转租。";
                    tags = name + ",预算,一居,两居";
            }
            jdbc.update("INSERT INTO article (title,category,city_code,cover_img,summary,content,author,views,tags,publish_time,status) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,1)",
                    title, cat, code, nextArticleCover(), summary, content, "悦居研究院",
                    180 + Math.abs((code + cat).hashCode()) % 800, tags,
                    Date.valueOf(LocalDate.of(2026, 9, 10).plusDays(i * 9 + code.length() % 20)));
        }
    }

    private static final int[] GALLERY_STEP = {1, 7, 11, 3, 13};

    private int coprime(int step, int size) {
        int m = step;
        while (gcd(m, size) != 1) {
            m++;
        }
        return m;
    }

    private int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    private List<String> readLines(String resource) {
        List<String> list = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(resource).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String name = line.trim();
                if (!name.isEmpty()) {
                    list.add(name);
                }
            }
        } catch (Exception ex) {
            log.warn("读取 {} 失败: {}", resource, ex.getMessage());
        }
        return list;
    }

    private void ensureCity(Map<String, Object> city) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM city WHERE code = ?", Long.class, str(city, "code"));
        if (!ids.isEmpty()) {
            jdbc.update("UPDATE city SET cover_img = ?, intro = ?, districts = ? WHERE code = ?",
                    str(city, "cover"), str(city, "intro"), joinList(city.get("districts")), str(city, "code"));
            return;
        }
        jdbc.update("INSERT INTO city (code,name,pinyin,province,region,tier,lat,lng,districts,hot,cover_img,intro,status) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1)",
                str(city, "code"), str(city, "name"), pinyin(str(city, "name")), str(city, "province"),
                str(city, "region"), str(city, "tier"), num(city, "lat"), num(city, "lng"),
                joinList(city.get("districts")), intVal(city, "hot"), str(city, "cover"), str(city, "intro"));
    }

    private void seedCity(Map<String, Object> city, int houseTarget, int photoQuota) {
        int photos = 0;
        String code = str(city, "code");
        String name = str(city, "name");
        List<String> districts = list(city.get("districts"));
        List<String> landmarks = list(city.get("landmarks"));
        int rentBase = intVal(city, "rentBase");
        List<Long> communities = new ArrayList<>();
        long seeded = jdbc.queryForObject("SELECT COUNT(1) FROM community WHERE city_code = ?", Long.class, code);
        if (seeded == 0) {
            for (int i = 0; i < 6; i++) {
                String district = districts.get(i % districts.size());
                String landmark = landmarks.get(i % landmarks.size());
                String communityName = name + "·" + landmark + COMMUNITY_SUFFIX[i % COMMUNITY_SUFFIX.length];
                long id = insert("INSERT INTO community (name,city_code,district,area,address,build_year,building_count,"
                                + "household_count,green_rate,parking_rate,property_fee,developer,property_company,"
                                + "avg_unit_price,rent_avg,metro_line,metro_station,metro_distance,tags,cover_img,intro,lat,lng,status) "
                                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                        communityName, code, district, district, district + landmark + "路" + (18 + i * 7) + "号",
                        2006 + (i % 12), 8 + i * 2, 860 + i * 460, 26 + i * 3, 18 + i * 5, 2.3 + i * 0.4,
                        name + "城建", name + "物业服务", rentBase * (8 + i), rentBase,
                        "地铁" + (1 + i % 4) + "号线", landmark + "站", 320 + i * 160,
                        "近地铁,成熟社区,生活便利", nextCommunityCover(),
                        communityName + "位于" + district + "，建成于" + (2006 + (i % 12)) + "年前后，"
                                + "小区内有便利店和快递柜，步行可到" + landmark + "商圈。", num(city, "lat") + i * 0.006,
                        num(city, "lng") + i * 0.005);
                communities.add(id);
            }
        } else {
            int communityLimit = "dalian".equals(code) ? 50 : 6;
            communities.addAll(jdbc.queryForList(
                    "SELECT id FROM community WHERE city_code = ? ORDER BY id ASC LIMIT ?", Long.class, code, communityLimit));
        }

        List<Long> agents = new ArrayList<>();
        seeded = jdbc.queryForObject("SELECT COUNT(1) FROM agent WHERE city_code = ?", Long.class, code);
        if (seeded == 0) {
            for (int i = 0; i < 2; i++) {
                String person = SURNAMES[(name.hashCode() + i * 7) % SURNAMES.length]
                        + GIVEN_NAMES[(name.hashCode() + i * 11 + 3) % GIVEN_NAMES.length];
                String district = districts.get(i % districts.size());
                long id = insert("INSERT INTO agent (name,phone,agency,title,city_code,district,years,deals,rating,tags,intro,status) "
                                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,1)",
                        person, "138" + String.format("%08d", Math.abs((name + i).hashCode()) % 100000000),
                        name + "安居" + (i + 1) + "店", i == 0 ? "租赁顾问" : "金牌经纪人", code, district,
                        3 + i * 2, 60 + i * 45, i == 0 ? 4.8 : 4.9,
                        "熟悉" + district + ",响应快,签约经验", "在" + name + "做租赁第" + (3 + i * 2) + "年，主要负责"
                                + district + "与" + landmarks.get(i + 1) + "一带，报价和费用会提前写清楚。");
                agents.add(id);
            }
        } else {
            int agentLimit = "dalian".equals(code) ? 50 : 2;
            agents.addAll(jdbc.queryForList(
                    "SELECT id FROM agent WHERE city_code = ? ORDER BY id ASC LIMIT ?", Long.class, code, agentLimit));
        }

        for (int i = 0; i < houseTarget; i++) {
            long communityId = communities.isEmpty() ? 0 : communities.get(i % communities.size());
            Map<String, Object> community = jdbc.queryForMap(
                    "SELECT name,district,area,metro_line,metro_station FROM community WHERE id = ?", communityId);
            String communityName = str(community, "name");
            String shortCommunity = communityName.startsWith(name + "·")
                    ? communityName.substring((name + "·").length()) : communityName;
            String district = str(community, "district");
            String area = str(community, "area");
            String metroLine = str(community, "metro_line");
            String metroStation = str(community, "metro_station");
            String layout = LAYOUTS[i % LAYOUTS.length];
            int rooms = "一室一厅".equals(layout) ? 1 : "合租主卧".equals(layout) ? 1 : "三室两厅".equals(layout) ? 3 : 2;
            int halls = "合租主卧".equals(layout) ? 0 : ("两室两厅".equals(layout) || "三室两厅".equals(layout)) ? 2 : 1;
            double areaSize = "合租主卧".equals(layout) ? 18 + (i % 5) * 2 : 46 + rooms * 18 + (i % 3) * 4;
            int type = "合租主卧".equals(layout) ? 2 : ("一室一厅".equals(layout) && i % 3 == 0 ? 3 : 1);
            int rent = Math.round(rentBase * rentFactor(layout) * districtFactor(i) / 10f) * 10;
            java.util.ArrayDeque<String> pool = "合租主卧".equals(layout) ? bedroomCovers : livingCovers;
            if (pool.isEmpty()) {
                pool = pool == livingCovers ? bedroomCovers : livingCovers;
            }
            String cover = null;
            if (photos < photoQuota && !pool.isEmpty()) {
                cover = "assets/images/listings/" + pool.poll();
                photos++;
                coverCount++;
            }
            String gallery = galleryFor(cover, globalHouseIndex++);
            String title = shortCommunity + "·" + (i % 2 == 0 ? "南北通透" : "拎包入住") + " " + layout
                    + " " + String.format("%,d", rent) + " 元/月";
            String intro = introFor(name, district, area, metroStation, shortCommunity, layout, i);
            LocalDate publish = LocalDate.of(2026, 9, 1).plusDays((i * 3 + name.length()) % 88);
            LocalDate available = LocalDate.of(2026, 12, 1).plusDays(i % 25);
            long agentId = agents.isEmpty() ? 0 : agents.get(i % agents.size());
            int totalFloor = 7 + (i % 26);
            int floor = 1 + (i % totalFloor);
            jdbc.update("INSERT INTO house (type_id,community_id,agent_id,title,subtitle,city_code,district,street,address,"
                            + "layout,room_count,hall_count,area,floor,total_floor,orientation,decoration,monthly_rent,"
                            + "deposit_rule,service_fee,metro_line,metro_station,metro_distance,tags,cover_img,gallery,intro,"
                            + "highlights,lat,lng,elevator,view_count,available_date,status,featured,publish_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    (long) type, communityId, agentId, title, i % 2 == 0 ? "房东直租，可预约看房" : "支持视频看房，图片为 AI 示意",
                    code, district, shortCommunity, district + shortCommunity + " " + (1 + i % 12) + "号楼",
                    layout, rooms, halls, BigDecimal.valueOf(areaSize).setScale(1, java.math.RoundingMode.HALF_UP),
                    floor, totalFloor, ORIENTATIONS[i % ORIENTATIONS.length],                    DECORATIONS[i % DECORATIONS.length], rent, i % 3 == 0 ? "押一付一" : "押一付三",
                    i % 4 == 0 ? rent / 20 : 0, metroLine, metroStation, 260 + (i % 5) * 180,
                    tagsFor(i), cover, gallery, intro, highlightsFor(i),
                    num(city, "lat") + (i % 7 - 3) * 0.006 + (i / 7 - 1) * 0.0025,
                    num(city, "lng") + (i % 5 - 2) * 0.007 + (i / 5 % 3 - 1) * 0.0021, i % 6 == 0 ? 0 : 1, 80 + (i * 17) % 900,
                    Date.valueOf(available), 1, i < FEATURED_PER_CITY ? 1 : 0, Date.valueOf(publish));
        }

        // 小区封面取自独立图池（见 nextCommunityCover），不再继承房源首图，避免不同城市小区撞同一张图。

        seeded = jdbc.queryForObject("SELECT COUNT(1) FROM poi WHERE city_code = ?", Long.class, code);
        if (seeded == 0) {
            for (int i = 0; i < 4; i++) {
                String district = districts.get(i % districts.size());
                jdbc.update("INSERT INTO poi (name,type,city_code,district,lat,lng,remark) VALUES (?,?,?,?,?,?,?)",
                        name + "·" + landmarks.get(i % landmarks.size()), i == 0 ? "商圈" : i == 1 ? "交通" : i == 2 ? "产业园" : "生活",
                        code, district, num(city, "lat") + i * 0.008, num(city, "lng") + i * 0.006,
                        district + "常用生活与通勤地点");
            }
        }

        seeded = jdbc.queryForObject("SELECT COUNT(1) FROM article WHERE city_code = ?", Long.class, code);
        if (seeded == 0) {
            String title = name + "租房地图：" + landmarks.get(0) + "、" + landmarks.get(1) + "怎么选";
            String summary = "按通勤、预算和房龄三个维度拆开看，" + name + "并不是越靠近市中心越适合。";
            String content = "<p>" + name + "的租房半径，通常由工作地点决定。沿" + landmarks.get(0) + "一线，"
                    + "一居室和两居室的挂牌量最大，适合刚工作两三年的人；" + landmarks.get(1) + "周边房龄偏新，"
                    + "但物业费与租金也更高。</p><p>如果预算控制在 " + rentBase + " 元上下，建议优先看"
                    + districts.get(0) + "与" + districts.get(1) + "的地铁沿线小区，把通勤时间控制在四十分钟以内。"
                    + "签约前确认供暖、隔音和押金退还条款，比只看照片更重要。</p>";
            jdbc.update("INSERT INTO article (title,category,city_code,cover_img,summary,content,author,views,tags,publish_time,status) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,1)",
                    title, "城市指南", code, nextArticleCover(), summary, content, "悦居城市研究组",
                    180 + Math.abs(name.hashCode()) % 800, name + ",租房,通勤,预算",
                    Date.valueOf(LocalDate.of(2026, 11, 1).plusDays(cityIndexFromCode(code))));
        }
        seedGuideArticles(code, name, districts, landmarks, rentBase);

        seeded = jdbc.queryForObject("SELECT COUNT(1) FROM market_stat WHERE city_code = ?", Long.class, code);
        if (seeded == 0) {
            for (int d = 0; d < districts.size(); d++) {
                for (int m = 0; m < 12; m++) {
                    YearMonth ym = YearMonth.of(2025, 12).plusMonths(m);
                    int rent = Math.round(rentBase * (0.92f + m * 0.008f) * (1.08f - d * 0.06f));
                    int sale = Math.round(rent * (8.2f + d * 0.4f) + 1800);
                    jdbc.update("INSERT INTO market_stat (city_code,district,month,avg_unit_price,rent_avg,listing_count) "
                                    + "VALUES (?,?,?,?,?,?)",
                            code, districts.get(d), ym.toString(), sale, rent, 26 + d * 5 + m);
                }
            }
        }
    }

    private void seedDalianMarketIfEmpty(Map<String, Object> city) {
        long seeded = jdbc.queryForObject("SELECT COUNT(1) FROM market_stat WHERE city_code = 'dalian'", Long.class);
        if (seeded > 0) {
            return;
        }
        List<String> districts = list(city.get("districts"));
        for (int d = 0; d < districts.size(); d++) {
            for (int m = 0; m < 12; m++) {
                YearMonth ym = YearMonth.of(2025, 12).plusMonths(m);
                int rent = Math.round(2600 * (0.92f + m * 0.008f) * (1.06f - d * 0.05f));
                jdbc.update("INSERT INTO market_stat (city_code,district,month,avg_unit_price,rent_avg,listing_count) "
                                + "VALUES (?,?,?,?,?,?)", "dalian", districts.get(d), ym.toString(),
                        rent * 8 + 1200, rent, 24 + d * 4 + m);
            }
        }
    }

    private long insert(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keyHolder);
        Long id = JdbcKeyUtil.id(keyHolder);
        if (id == null) {
            throw new IllegalStateException("插入后未获取主键：" + sql.substring(0, Math.min(60, sql.length())));
        }
        return id;
    }

    private String introFor(String city, String district, String area, String station,
                            String community, String layout, int i) {
        String[] openings = {
                "房子在" + district + area + "的" + community + "，楼龄不算新，但电梯、门禁和楼道都正常。",
                "这套是房东自住过的" + layout + "，" + community + "在" + district + "，生活配套成熟，楼下买菜方便。",
                "步行到" + station + "大约十分钟，晚上小区门口有便利店和夜宵摊。",
                "物业是本地公司，维修响应还算快；房间朝向" + (i % 2 == 0 ? "南北" : "东南") + "，白天采光够用。"
        };
        String[] details = {
                "厨房可以开火，燃气灶和抽油烟机都在，冰箱留给租客。",
                "卫生间干湿分离，热水器是去年换的；卧室衣柜和床垫齐全。",
                "房东不接受长租转租，签约时会把维修责任和押金退还写进合同。",
                "小区停车位偏紧张，适合地铁通勤；周末去" + area + "商圈骑车十几分钟。"
        };
        return openings[i % openings.length] + details[(i + 1) % details.length];
    }

    private String tagsFor(int i) {
        String[][] sets = {
                {"近地铁", "可开火", "随时看房"},
                {"拎包入住", "南向", "房东直租"},
                {"独立阳台", "民水民电", "可短租"},
                {"电梯房", "精装", "近商圈"},
                {"合租", "限女生", "包物业"}
        };
        return String.join(",", sets[i % sets.length]);
    }

    private String highlightsFor(int i) {
        String[] values = {"南向采光;独立厨房;可视频看房", "近地铁;民水民电;押一付一",
                "拎包入住;家电齐全;房东直租", "双阳台;干湿分离;小区安静",
                "合租主卧;限女生;包物业费"};
        return values[i % values.length];
    }

    private float rentFactor(String layout) {
        switch (layout) {
            case "合租主卧": return 0.52f;
            case "一室一厅": return 0.82f;
            case "两室一厅": return 1.0f;
            case "两室两厅": return 1.12f;
            default: return 1.36f;
        }
    }

    private float districtFactor(int i) {
        float[] factors = {1.08f, 1.0f, 0.94f, 0.86f};
        return factors[i % factors.length];
    }

    private int cityIndexFromCode(String code) {
        return Math.abs(code.hashCode()) % 22;
    }

    private String joinList(Object value) {
        if (value instanceof List) {
            return String.join(",", list(value));
        }
        return String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private List<String> list(Object value) {
        if (value instanceof List) {
            List<String> result = new ArrayList<>();
            for (Object item : (List<Object>) value) {
                result.add(String.valueOf(item));
            }
            return result;
        }
        return new ArrayList<>();
    }

    private String str(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private int intVal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Number ? ((Number) value).intValue() : Integer.parseInt(String.valueOf(value));
    }

    private double num(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : Double.parseDouble(String.valueOf(value));
    }

    private String pinyin(String name) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("大连", "dalian"); map.put("北京", "beijing"); map.put("上海", "shanghai");
        map.put("广州", "guangzhou"); map.put("深圳", "shenzhen"); map.put("杭州", "hangzhou");
        map.put("南京", "nanjing"); map.put("苏州", "suzhou"); map.put("成都", "chengdu");
        map.put("重庆", "chongqing"); map.put("武汉", "wuhan"); map.put("西安", "xian");
        map.put("长沙", "changsha"); map.put("郑州", "zhengzhou"); map.put("天津", "tianjin");
        map.put("青岛", "qingdao"); map.put("济南", "jinan"); map.put("沈阳", "shenyang");
        map.put("长春", "changchun"); map.put("哈尔滨", "haerbin"); map.put("石家庄", "shijiazhuang");
        map.put("太原", "taiyuan"); map.put("合肥", "hefei"); map.put("南昌", "nanchang");
        map.put("福州", "fuzhou"); map.put("厦门", "xiamen"); map.put("昆明", "kunming");
        map.put("贵阳", "guiyang"); map.put("南宁", "nanning"); map.put("海口", "haikou");
        map.put("兰州", "lanzhou"); map.put("西宁", "xining"); map.put("银川", "yinchuan");
        map.put("乌鲁木齐", "wulumuqi"); map.put("呼和浩特", "huhehaote"); map.put("拉萨", "lasa");
        return map.getOrDefault(name, name);
    }
}







