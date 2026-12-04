/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 演示数据自举：小区 50、经纪人 50、资讯 50、房源 60、租客 50、订单/预约/评价 60、
 * 求租 50、收藏 60、行情 96。只在 seed_meta 无标记时执行一次，既适配旧库也适配空库。
 */
package com.yueju.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Order(1)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String SEED_KEY = "catalog-v1";

    private static final String[] HOUSE_IMAGES = {
            "house-01.jpg", "house-02.jpg", "house-03.jpg", "house-04.jpg",
            "house-05.jpg", "house-06.jpg", "house-07.jpg", "house-08.jpg",
            "house-09.jpg", "house-10.jpg", "house-11.jpg", "house-12.jpg",
            "house-13.jpg", "house-14.jpg", "house-15.jpg", "house-16.jpg"
    };

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    private final Map<String, DistrictProfile> profiles = new LinkedHashMap<>();
    private final List<CommunitySeed> communities = new ArrayList<>();
    private final List<HouseRow> houses = new ArrayList<>();

    public DemoDataSeeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        buildProfiles();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long seeded = jdbc.queryForObject("SELECT COUNT(1) FROM seed_meta WHERE seed_key = ?", Long.class, SEED_KEY);
        if (seeded != null && seeded > 0) {
            return;
        }
        long begin = System.currentTimeMillis();
        seedCommunities();
        seedAgents();
        assignLegacyHouses();
        seedHouses();
        seedArticles();
        seedMarket();
        seedPois();
        seedTenants();
        seedOrders();
        seedViewings();
        seedComments();
        seedDemands();
        seedFavorites();
        refreshCommunityRent();
        int updated = jdbc.update("UPDATE seed_meta SET applied_time = CURRENT_TIMESTAMP WHERE seed_key = ?", SEED_KEY);
        if (updated == 0) {
            jdbc.update("INSERT INTO seed_meta (seed_key) VALUES (?)", SEED_KEY);
        }
        log.info("演示数据自举完成：小区 {}、房源 {}、经纪人 50、资讯 50，用时 {} ms",
                communities.size(), houses.size(), System.currentTimeMillis() - begin);
    }

    // ==================== 区域画像 ====================
    private void buildProfiles() {
        profiles.put("中山区", new DistrictProfile("中山区", new String[]{"青泥洼桥", "中山广场", "东港", "老虎滩", "桃源"},
                13500, 3200, "2号线", "中山广场站", "老城烟火与东港海景并存，商业密度最高", "district-zhongshan.jpg"));
        profiles.put("西岗区", new DistrictProfile("西岗区", new String[]{"人民广场", "奥林匹克", "付家庄", "北京街"},
                12200, 2800, "2号线", "人民广场站", "公园、学区与滨海路西段，生活节奏偏慢", "district-laohutan.jpg"));
        profiles.put("沙河口区", new DistrictProfile("沙河口区", new String[]{"星海广场", "西安路", "和平广场", "黑石礁", "春柳"},
                13200, 3000, "1号线", "西安路站", "商圈与高校密集，租房需求最活跃", "district-xinghai.jpg"));
        profiles.put("甘井子区", new DistrictProfile("甘井子区", new String[]{"华南", "泉水", "泡崖", "山东路", "南关岭"},
                10200, 2300, "1号线", "华南广场站", "大型社区集中，租金友好，适合家庭与通勤族", "district-jinshitan.jpg"));
        profiles.put("高新园区", new DistrictProfile("高新园区", new String[]{"软件园", "凌水", "小平岛", "七贤岭", "龙王塘"},
                14800, 2900, "1号线", "七贤岭站", "软件园与高校双轮驱动，青年租客占比高", "district-xinghai.jpg"));
        profiles.put("金州区", new DistrictProfile("金州区", new String[]{"金州老城", "五彩城", "金石滩", "大黑山"},
                8200, 1800, "3号线", "金州站", "老城生活成本低，金石滩带度假属性", "district-jinshitan.jpg"));
        profiles.put("旅顺口区", new DistrictProfile("旅顺口区", new String[]{"旅顺开发区", "太阳沟", "白玉山", "和平公园"},
                7000, 1500, "12号线", "旅顺站", "历史街区与海景资源，安静、低密度", "district-lvshun.jpg"));
        profiles.put("开发区", new DistrictProfile("开发区", new String[]{"滨海路", "安盛", "小窑湾", "双D港", "童牛岭"},
                9200, 1900, "3号线", "开发区站", "产业与高校混合，次新房源多，租金梯度平缓", "district-venice.jpg"));
    }

    // ==================== 小区 ====================
    private void seedCommunities() {
        long nextId = nextId("community");
        List<CommunitySeed> seeds = communitySeeds();
        communities.addAll(seeds);
        for (int i = 0; i < seeds.size(); i++) {
            CommunitySeed seed = seeds.get(i);
            DistrictProfile profile = profiles.get(seed.district);
            int buildYear = seed.buildYear;
            int avgPrice = profile.priceBase + (buildYear - 2005) * 90 + (i % 7) * 160;
            int rentAvg = profile.rentBase + (seed.tags.contains("海景") ? 500 : 0) + (i % 4) * 80;
            BigDecimal green = BigDecimal.valueOf(30 + (i % 5) * 3);
            BigDecimal parking = BigDecimal.valueOf(55 + (i % 6) * 6);
            BigDecimal fee = BigDecimal.valueOf(2.4 + (i % 5) * 0.4);
            // 小区封面在 HOUSE_IMAGES 池内轮转，同页（12 张）内不重复，也不复用区县占位图。
            String cover = "assets/images/" + HOUSE_IMAGES[i % HOUSE_IMAGES.length];
            String intro = String.format(Locale.ROOT,
                    "%s位于%s%s，%d 年建成，共 %d 栋、约 %d 户。社区距%s%s约 %d 米，%s。在租以%s为主，"
                            + "周边生活配套成熟，适合看重通勤与社区稳定度的租客。",
                    seed.name, seed.district, seed.area, buildYear, seed.buildings, seed.households,
                    seed.metroLine, seed.metroStation, seed.metroDistance,
                    seed.tags.replace(",", "、"), seed.area.contains("海") ? "一居与两居" : "两居与三居");
            String address = "大连市" + seed.district + seed.area + " " + (10 + i) + " 号";
            double lat = 38.86 + (i % 10) * 0.011;
            double lng = 121.52 + (i / 10) * 0.035 + (i % 5) * 0.008;
            jdbc.update("INSERT INTO community (id,name,district,area,address,build_year,building_count,"
                            + "household_count,green_rate,parking_rate,property_fee,developer,property_company,"
                            + "avg_unit_price,rent_avg,metro_line,metro_station,metro_distance,tags,cover_img,intro,"
                            + "lat,lng,status) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                    nextId + i, seed.name, seed.district, seed.area, address, buildYear, seed.buildings,
                    seed.households, green, parking, fee, seed.district + "城市建设集团",
                    seed.district + "安居物业", avgPrice, rentAvg, seed.metroLine, seed.metroStation,
                    seed.metroDistance, seed.tags, cover, intro, lat, lng);
            seed.id = nextId + i;
            seed.lat = lat;
            seed.lng = lng;
        }
        log.info("小区种子写入 {} 条", seeds.size());
    }

    private List<CommunitySeed> communitySeeds() {
        List<CommunitySeed> list = new ArrayList<>();
        list.add(new CommunitySeed("东港印象", "中山区", "东港", 2016, 1200, 12, "2号线", "东港站", 600, "海景,近地铁,次新"));
        list.add(new CommunitySeed("青云林海", "中山区", "青云", 2008, 860, 9, "5号线", "青云街站", 400, "山景,安静,老城"));
        list.add(new CommunitySeed("明泽湖小区", "中山区", "明泽", 2003, 640, 7, "2号线", "中山广场站", 800, "湖景,老城,学区"));
        list.add(new CommunitySeed("中山九号", "中山区", "中山广场", 2012, 420, 4, "2号线", "中山广场站", 300, "精装,商圈,地铁口"));
        list.add(new CommunitySeed("桃源里", "中山区", "桃源", 2018, 980, 10, "5号线", "桃源站", 500, "次新,山景,亲子"));
        list.add(new CommunitySeed("老虎滩碧浪园", "中山区", "老虎滩", 2002, 720, 8, "5号线", "虎滩新区站", 900, "海景,景区,安静"));
        list.add(new CommunitySeed("人民广场壹号", "西岗区", "人民广场", 2015, 680, 6, "2号线", "人民广场站", 350, "商圈,精装,地铁口"));
        list.add(new CommunitySeed("奥林匹克花园", "西岗区", "奥林匹克", 2006, 1100, 11, "2号线", "人民广场站", 700, "近公园,学区,成熟社区"));
        list.add(new CommunitySeed("付家庄海韵", "西岗区", "付家庄", 2009, 520, 5, "5号线", "虎滩新区站", 1200, "海景,安静,低密"));
        list.add(new CommunitySeed("北京街小区", "西岗区", "北京街", 1998, 760, 9, "2号线", "人民广场站", 900, "老城,生活便利,学区"));
        list.add(new CommunitySeed("星海人家", "沙河口区", "星海广场", 2004, 1500, 14, "1号线", "星海广场站", 500, "海景,成熟社区,学区"));
        list.add(new CommunitySeed("亿达世纪城", "沙河口区", "西安路", 2007, 1800, 16, "1号线", "西安路站", 400, "商圈,地铁,学区"));
        list.add(new CommunitySeed("罗斯福公馆", "沙河口区", "西安路", 2013, 600, 4, "1号线", "西安路站", 200, "公寓,商圈,精装"));
        list.add(new CommunitySeed("侯一小区", "沙河口区", "侯家沟", 1992, 900, 12, "1号线", "兴工街站", 900, "老城,生活便利,低价"));
        list.add(new CommunitySeed("马栏广场小区", "沙河口区", "马栏", 2000, 780, 8, "2号线", "马栏广场站", 600, "广场,生活便利,安静"));
        list.add(new CommunitySeed("黑石礁海景苑", "沙河口区", "黑石礁", 2010, 560, 5, "1号线", "黑石礁站", 300, "海景,高校,地铁"));
        list.add(new CommunitySeed("和平广场公寓", "沙河口区", "和平广场", 2017, 480, 3, "1号线", "富国街站", 500, "公寓,商圈,精装"));
        list.add(new CommunitySeed("春柳人家", "沙河口区", "春柳", 1998, 820, 10, "1号线", "春柳站", 400, "老城,低价,生活便利"));
        list.add(new CommunitySeed("华南新城", "甘井子区", "华南", 2011, 1600, 15, "1号线", "华南广场站", 300, "商圈,地铁,亲子"));
        list.add(new CommunitySeed("泉水新城", "甘井子区", "泉水", 2008, 2200, 18, "1号线", "泉水站", 500, "大型社区,低价,亲子"));
        list.add(new CommunitySeed("泡崖小区", "甘井子区", "泡崖", 1999, 1900, 20, "1号线", "泡崖站", 700, "老城,低价,生活便利"));
        list.add(new CommunitySeed("山东路小区", "甘井子区", "山东路", 2003, 1200, 12, "1号线", "山东路站", 400, "成熟社区,低价,地铁"));
        list.add(new CommunitySeed("金家街小区", "甘井子区", "金家街", 1996, 860, 9, "1号线", "金家街站", 300, "老城,低价,学区"));
        list.add(new CommunitySeed("大连北站壹号", "甘井子区", "南关岭", 2019, 760, 6, "1号线", "大连北站", 500, "次新,高铁,地铁"));
        list.add(new CommunitySeed("机场前小区", "甘井子区", "机场", 2005, 940, 10, "2号线", "机场站", 600, "交通,成熟社区,低价"));
        list.add(new CommunitySeed("美林园", "甘井子区", "辛寨子", 2003, 1300, 13, "2号线", "辛寨子站", 800, "成熟社区,学区,安静"));
        list.add(new CommunitySeed("软件园壹号", "高新园区", "软件园", 2014, 1100, 9, "1号线", "七贤岭站", 600, "近软件园,精装,青年"));
        list.add(new CommunitySeed("亿达峦翠园", "高新园区", "凌水", 2008, 980, 10, "1号线", "七贤岭站", 900, "山景,学区,成熟社区"));
        list.add(new CommunitySeed("小平岛海景城", "高新园区", "小平岛", 2012, 860, 8, "1号线", "小平岛站", 700, "海景,低密,安静"));
        list.add(new CommunitySeed("龙王塘海苑", "高新园区", "龙王塘", 2015, 620, 6, "12号线", "龙王塘站", 900, "海景,安静,度假"));
        list.add(new CommunitySeed("七贤岭公寓", "高新园区", "七贤岭", 2019, 520, 4, "1号线", "七贤岭站", 200, "公寓,地铁,青年"));
        list.add(new CommunitySeed("东软青年社区", "高新园区", "软件园", 2020, 700, 5, "1号线", "七贤岭站", 500, "青年社区,精装,月付"));
        list.add(new CommunitySeed("海事大学家属院", "高新园区", "凌海", 1998, 600, 8, "1号线", "海事大学站", 400, "学区,安静,高校"));
        list.add(new CommunitySeed("高新万达华府", "高新园区", "万达", 2016, 900, 7, "1号线", "七贤岭站", 800, "商圈,次新,精装"));
        list.add(new CommunitySeed("金州新城", "金州区", "金州老城", 2010, 1400, 14, "3号线", "金州站", 600, "成熟社区,低价,学区"));
        list.add(new CommunitySeed("五彩城", "金州区", "五彩城", 2004, 800, 8, "3号线", "五彩城站", 300, "商圈,生活便利,低价"));
        list.add(new CommunitySeed("金石滩海景城", "金州区", "金石滩", 2013, 620, 6, "3号线", "金石滩站", 1200, "海景,度假,低密"));
        list.add(new CommunitySeed("金玛商城公寓", "金州区", "金玛", 2011, 460, 3, "3号线", "金州站", 700, "公寓,商圈,月付"));
        list.add(new CommunitySeed("大黑山人家", "金州区", "大黑山", 2009, 540, 5, "3号线", "九里站", 1500, "山景,安静,度假"));
        list.add(new CommunitySeed("三十里堡小区", "金州区", "三十里堡", 2006, 680, 6, "3号线", "三十里堡站", 400, "低价,安静,成熟社区"));
        list.add(new CommunitySeed("旅顺开发区海苑", "旅顺口区", "旅顺开发区", 2014, 720, 7, "12号线", "旅顺新港站", 1000, "海景,次新,安静"));
        list.add(new CommunitySeed("世界和平公园壹号", "旅顺口区", "和平公园", 2016, 560, 4, "12号线", "塔河湾站", 800, "海景,公园,低密"));
        list.add(new CommunitySeed("太阳沟老街", "旅顺口区", "太阳沟", 1995, 380, 6, "12号线", "旅顺站", 1200, "老城,历史,安静"));
        list.add(new CommunitySeed("白玉山小区", "旅顺口区", "白玉山", 2002, 520, 7, "12号线", "旅顺站", 900, "山景,老城,低价"));
        list.add(new CommunitySeed("旅顺新城里", "旅顺口区", "新城", 2011, 860, 9, "12号线", "旅顺站", 700, "成熟社区,低价,学区"));
        list.add(new CommunitySeed("开发区滨海城", "开发区", "滨海路", 2015, 980, 9, "3号线", "开发区站", 800, "海景,次新,精装"));
        list.add(new CommunitySeed("安盛花园", "开发区", "安盛", 2008, 1100, 11, "3号线", "开发区站", 400, "商圈,成熟社区,学区"));
        list.add(new CommunitySeed("小窑湾壹号", "开发区", "小窑湾", 2019, 760, 6, "3号线", "小窑湾站", 600, "次新,海景,低密"));
        list.add(new CommunitySeed("双D港青年城", "开发区", "双D港", 2017, 900, 7, "3号线", "双D港站", 500, "青年社区,精装,月付"));
        list.add(new CommunitySeed("童牛岭小区", "开发区", "童牛岭", 2005, 620, 6, "3号线", "开发区站", 900, "山景,安静,成熟社区"));
        return list;
    }

    // ==================== 经纪人 ====================
    private void seedAgents() {
        long nextId = nextId("agent");
        String[] names = {
                "王海涛", "李萌", "张启明", "刘畅", "陈思远", "赵欣然", "孙浩", "周雨桐", "吴迪", "郑凯",
                "冯雪", "蒋文博", "韩梅", "杨帆", "朱琳", "徐磊", "高鹏", "林晓", "何静", "郭强",
                "马丽", "罗宇", "梁静", "宋佳", "唐磊", "许飞", "邓超", "曹颖", "彭博", "曾晶",
                "肖楠", "田甜", "董浩", "潘婷", "袁野", "于洋", "蒋欣", "蔡明", "余薇", "杜航",
                "魏然", "程露", "吕梁", "丁宁", "沈括", "任杰", "姚远", "卢珊", "崔健", "谭松"
        };
        String[] districts = profiles.keySet().toArray(new String[0]);
        for (int i = 0; i < names.length; i++) {
            String district = districts[i % districts.length];
            DistrictProfile profile = profiles.get(district);
            int years = 2 + (i * 3) % 10;
            int deals = 45 + (i * 37) % 360;
            double rating = 4.6 + (i % 5) * 0.1;
            String title = deals >= 250 ? "金牌经纪人" : deals >= 120 ? "资深租赁顾问" : "租赁顾问";
            String agency = i < 24 ? "悦居自营·" + profile.metroStation + "店"
                    : "悦居合作·" + district + "安居房产";
            String tags = profile.areas[0] + "熟悉,地铁盘,长租客户";
            String intro = String.format(Locale.ROOT,
                    "从业 %d 年，主做%s%s一带，累计成交 %d 单，评分 %.1f。看房前会先把费用、楼层与通勤说清楚，"
                            + "不靠“先看再说”促成。", years, district, profile.areas[0], deals, rating);
            String phone = "138" + String.format(Locale.ROOT, "%08d", 10000000 + i * 7919);
            jdbc.update("INSERT INTO agent (id,name,phone,agency,title,district,years,deals,rating,tags,intro,status)"
                            + " VALUES (?,?,?,?,?,?,?,?,?,?,?,1)",
                    nextId + i, names[i], phone, agency, title, district, years, deals,
                    BigDecimal.valueOf(rating), tags, intro);
        }
        log.info("经纪人种子写入 50 条");
    }

    // ==================== 房源 ====================
    private void assignLegacyHouses() {
        List<Map<String, Object>> legacy = jdbc.queryForList(
                "SELECT id, district FROM house WHERE community_id IS NULL ORDER BY id");
        Map<String, Integer> cursor = new LinkedHashMap<>();
        for (Map<String, Object> row : legacy) {
            Long houseId = ((Number) row.get("ID") != null ? (Number) row.get("ID") : (Number) row.get("id")).longValue();
            String district = String.valueOf(row.get("DISTRICT") != null ? row.get("DISTRICT") : row.get("district"));
            List<CommunitySeed> list = communitiesByDistrict(district);
            if (list.isEmpty()) {
                continue;
            }
            int index = cursor.getOrDefault(district, 0) % list.size();
            CommunitySeed community = list.get(index);
            cursor.put(district, index + 1);
            Long agentId = pickAgent(district, index);
            jdbc.update("UPDATE house SET community_id=?, agent_id=?, elevator=COALESCE(elevator,1),"
                            + " view_count=COALESCE(view_count, 40 + id % 200),"
                            + " available_date=COALESCE(available_date, CURRENT_DATE) WHERE id=?",
                    community.id, agentId, houseId);
        }
        if (!legacy.isEmpty()) {
            log.info("旧房源 {} 套已挂接到小区与经纪人", legacy.size());
        }
    }

    private void seedHouses() {
        long nextId = nextId("house");
        int seq = 0;
        long total = count("house");
        for (CommunitySeed community : communities) {
            if (countByCommunity(community.id) == 0 && total < 60) {
                insertHouse(nextId + seq, community, seq, total);
                seq++;
                total++;
            }
        }
        int extra = 0;
        while (total < 60) {
            CommunitySeed community = communities.get(extra % communities.size());
            insertHouse(nextId + seq, community, seq, total);
            seq++;
            extra++;
            total++;
        }
        log.info("房源补足到 {} 套（新增 {} 套）", total, seq);
    }

    private void insertHouse(long id, CommunitySeed community, int seq, long featuredIndex) {
        DistrictProfile profile = profiles.get(community.district);
        int area = 38 + (seq * 7) % 92;
        int rooms = area < 50 ? 1 : area < 78 ? 2 : 3;
        String layout = rooms == 1 ? "1室1厅1卫"
                : rooms == 2 ? (area < 70 ? "2室1厅1卫" : "2室2厅1卫")
                : (area < 105 ? "3室1厅1卫" : "3室2厅2卫");
        String[] orientations = {"南", "南北", "东南", "南", "西南", "东"};
        String orientation = orientations[seq % orientations.length];
        String[] decorations = {"精装", "精装", "简装", "豪装", "精装"};
        String decoration = decorations[seq % decorations.length];
        int totalFloor = Math.min(33, Math.max(6, 6 + (community.buildYear - 1995) / 2));
        int floor = 2 + seq % Math.max(1, totalFloor - 2);
        int elevator = totalFloor <= 7 ? (seq % 2) : 1;
        int typeId = community.name.contains("公寓") || community.name.contains("青年") ? 3
                : community.tags.contains("海景") ? 4 : (seq % 17 == 0 ? 2 : 1);
        int rent = (int) Math.round(profile.rentBase * (area / 70.0)
                * ("豪装".equals(decoration) ? 1.18 : "精装".equals(decoration) ? 1.05 : 0.88));
        rent = Math.max(1200, Math.min(7800, (rent / 50) * 50));
        if (community.tags.contains("海景")) {
            rent += 300;
        }
        String[] payRules = {"押一付三", "押一付一", "押一付三", "押二付一"};
        String pay = payRules[seq % payRules.length];
        String tags = community.tags + ",家电齐全," + (seq % 3 == 0 ? "可做饭," : "")
                + (rent < 2600 ? "月付," : "") + (seq % 4 == 0 ? "可短租," : "") + "拎包入住";
        String selling = community.tags.contains("海景") ? "推窗看海"
                : community.tags.contains("地铁") || community.metroDistance <= 500 ? "地铁口"
                : community.tags.contains("学区") ? "近学区" : "采光好";
        String layoutShort = rooms == 1 ? "一居" : rooms == 2 ? "两居" : "三居";
        String title = community.name + "·" + orientation + "向" + layoutShort + " " + selling;
        String subtitle = community.buildYear + " 年建成 · " + floor + "/" + totalFloor + " 层 · 距"
                + community.metroLine + community.metroStation + " " + community.metroDistance + " 米";
        String intro = String.format(Locale.ROOT,
                "房子在%s%s，建筑面积 %.0f ㎡，%s，%s朝向。%s，%s。步行到%s约 %d 米，"
                        + "楼下有便利店和社区食堂，适合在%s上班或上学的租客。",
                community.district, community.area, (double) area, layout, orientation,
                "豪装".equals(decoration) ? "全屋重新装修，家电齐全" : "装修保持得干净，家电可正常使用",
                elevator == 1 ? "有电梯，搬家方便" : "无电梯，但楼层不高",
                community.metroStation, community.metroDistance, profile.areas[0]);
        String highlights = (community.tags.contains("海景") ? "海景视野," : "")
                + (community.metroDistance <= 500 ? "地铁 500 米内," : "") + layout + "," + pay;
        String cover = "assets/images/" + HOUSE_IMAGES[seq % HOUSE_IMAGES.length];
        String gallery = cover + ",assets/images/" + HOUSE_IMAGES[(seq + 3) % HOUSE_IMAGES.length]
                + ",assets/images/" + HOUSE_IMAGES[(seq + 7) % HOUSE_IMAGES.length];
        LocalDate publish = LocalDate.of(2026, 10, 1).plusDays(seq % 50);
        Long agentId = pickAgent(community.district, seq);
        int viewCount = 40 + (seq * 7) % 300;
        jdbc.update("INSERT INTO house (id,type_id,community_id,agent_id,title,subtitle,district,street,address,"
                        + "layout,room_count,hall_count,area,floor,total_floor,orientation,decoration,monthly_rent,"
                        + "deposit_rule,service_fee,metro_line,metro_station,metro_distance,tags,cover_img,gallery,"
                        + "intro,highlights,lat,lng,elevator,view_count,status,featured,publish_time,available_date)"
                        + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?)",
                id, typeId, community.id, agentId, title, subtitle, community.district, community.area,
                "大连市" + community.district + community.area + " " + (10 + seq % 80) + " 号",
                layout, rooms, rooms == 1 ? 1 : (layout.contains("2厅") ? 2 : 1),
                BigDecimal.valueOf(area), floor, totalFloor, orientation, decoration, rent, pay,
                typeId == 3 ? rent / 20 : 0, community.metroLine, community.metroStation,
                community.metroDistance, tags, cover, gallery, intro, highlights,
                BigDecimal.valueOf(community.lat + (seq % 5) * 0.0012),
                BigDecimal.valueOf(community.lng + (seq % 7) * 0.0015),
                elevator, viewCount, featuredIndex < 10 ? 1 : 0, Date.valueOf(publish),
                Date.valueOf(publish.plusDays(5)));
        houses.add(new HouseRow(id, rent, community.district, community.id, title));
    }

    private Long pickAgent(String district, int seq) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM agent WHERE district = ? ORDER BY id", Long.class, district);
        if (ids.isEmpty()) {
            return null;
        }
        return ids.get(seq % ids.size());
    }

    private List<CommunitySeed> communitiesByDistrict(String district) {
        List<CommunitySeed> list = new ArrayList<>();
        for (CommunitySeed seed : communities) {
            if (seed.district.equals(district)) {
                list.add(seed);
            }
        }
        return list;
    }

    private long countByCommunity(Long communityId) {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE community_id = ?", Long.class, communityId);
        return value == null ? 0 : value;
    }

    // ==================== 资讯 ====================
    private void seedArticles() {
        long nextId = nextId("article");
        String[] districts = profiles.keySet().toArray(new String[0]);
        int index = 0;
        for (String district : districts) {
            DistrictProfile profile = profiles.get(district);
            for (int topic = 0; topic < 6; topic++) {
                String[] article = buildArticle(profile, topic, index);
                // 资讯封面在 HOUSE_IMAGES 池内按序号轮转，避免同一区县六篇文章共用一张图。
                insertArticle(nextId + index, article, HOUSE_IMAGES[index % HOUSE_IMAGES.length], index);
                index++;
            }
        }
        String[][] citywide = citywideArticles();
        for (String[] article : citywide) {
            insertArticle(nextId + index, article, HOUSE_IMAGES[index % HOUSE_IMAGES.length], index);
            index++;
        }
        log.info("资讯种子写入 {} 条", index);
    }

    private void insertArticle(long id, String[] article, String cover, int index) {
        LocalDate publish = LocalDate.of(2026, 6, 1).plusDays(index * 3);
        jdbc.update("INSERT INTO article (id,title,category,cover_img,summary,content,author,views,tags,"
                        + "publish_time,status) VALUES (?,?,?,?,?,?,?,?,?,?,1)",
                id, article[0], article[1], "assets/images/" + cover, article[2], article[3],
                "悦居研究院", 180 + (index * 37) % 900, article[4], Date.valueOf(publish));
    }

    private String[] buildArticle(DistrictProfile profile, int topic, int index) {
        String d = profile.name;
        String a0 = profile.areas[0];
        String a1 = profile.areas[1 % profile.areas.length];
        String a2 = profile.areas[2 % profile.areas.length];
        int rent = profile.rentBase;
        int price = profile.priceBase;
        switch (topic) {
            case 0:
                return new String[]{
                        d + "租房预算指南：" + rent + " 元/月能租到什么",
                        "租房指南",
                        "以 " + d + " 真实在租样本，拆解一居、两居与三居的租金梯度，并给出预算错配时的替代板块。",
                        String.format(Locale.ROOT,
                                "在%s，%d 元/月是主流两居的起点。按 2026 年 11 月的在租样本，%s与%s的一居集中在 %d-%d 元，"
                                        + "两居集中在 %d-%d 元，三居则要 %d 元起步。面积每增加 20 ㎡，租金大致上浮 400-700 元，"
                                        + "但装修与地铁距离带来的差价往往更大。\n\n"
                                        + "预算 2500 元以下，建议把范围放到%s或%s，用房龄换租金；预算 3500 元以上，"
                                        + "可以要求电梯、南向与近地铁三项同时满足，但仍要留意物业费与取暖费是否另计。\n\n"
                                        + "看房时先确认押付方式和费用清单。平台在租房源里约六成是押一付三，月付房源多集中在公寓与青年社区；"
                                        + "如果现金流紧张，优先看标注“月付”的房源，而不是先签年付再转租。",
                        d, rent, a0, a1, rent - 500, rent + 100, rent + 200, rent + 900, rent + 1500, a2, profile.areas[3 % profile.areas.length]),
                        d + ",预算,一居,两居"
                };
            case 1:
                return new String[]{
                        d + "板块测评：" + a0 + "、" + a1 + "、" + a2 + " 怎么选",
                        "区域测评",
                        "把 " + d + " 三个典型板块放在一起比较：租金、房龄、通勤与生活配套，各自适合什么人。",
                        String.format(Locale.ROOT,
                                "%s是%s最成熟的板块之一，商业与公交密集，房龄偏老但生活半径短；%s更偏居住，社区规模大、"
                                        + "物业稳定，适合一家人；%s的房龄相对新，租金也更高，愿意为品质多付 300-500 元的人可以优先看。\n\n"
                                        + "从在租结构看，%s的一居占比最高，适合单人通勤；%s的两居与三居更多，合租与家庭需求都能覆盖。"
                                        + "三个板块到%s地铁站的距离分别在 300-900 米之间，步行时间差异不大，真正拉开体验的是小区门禁、"
                                        + "电梯与停车。\n\n"
                                        + "选择顺序可以按“通勤地点 → 预算 → 房龄”排：在软件园或青泥洼桥上班，优先看地铁沿线；"
                                        + "预算固定在 2500 元以内，优先看房龄 15 年以上的成熟社区；对装修有要求，再把范围缩到次新小区。",
                        a0, d, a1, a2, a0, a1, profile.metroStation),
                        d + ",板块,通勤,租金"
                };
            case 2:
                return new String[]{
                        d + "看房避坑：这 5 个细节比装修更重要",
                        "避坑手册",
                        "从隔音、采光、电梯、费用到合同条款，给出可当场验证的检查顺序。",
                        String.format(Locale.ROOT,
                                "第一，隔音。白天看房容易忽略楼上与走廊的噪音，尽量在晚上七点后再去一次，关窗听五分钟。"
                                        + "第二，采光。南向不等于有光，注意楼间距与遮挡，冬季下午三点是最能暴露问题的时段。"
                                        + "第三，电梯与楼层。%s不少小区是 6-7 层无电梯，带行李或常搬东西的人要提前确认。\n\n"
                                        + "第四，费用。问清物业费、取暖费、网络与保洁是否包含在租金里，押金退还条件要写进合同；"
                                        + "“押一付三”之外再收服务费的，要让对方列出明细。第五，合同主体。核对房东身份证与房产证，"
                                        + "二房东要看到原合同里的转租授权。\n\n"
                                        + "最后提醒：%s地铁沿线的房源流动性高，看到合适的不要只靠线上沟通，预约看房后再做决定；"
                                        + "平台上的预约记录与订单会保留，后续出现纠纷也有据可查。",
                        d, d),
                        d + ",避坑,合同,费用"
                };
            case 3:
                return new String[]{
                        d + "签约与备案：从定金到入住的 6 个节点",
                        "政策流程",
                        "把定金、合同、付款、交接、备案与入住拆成六个节点，每个节点都给出要留存的材料。",
                        String.format(Locale.ROOT,
                                "节点一，定金。确认租金、押付方式与起租日后，再支付定金，收据上写明房源地址、金额与违约处理。"
                                        + "节点二，合同。逐条核对租期、租金、押金、维修责任、提前解约与转租条款，空白处划线。\n\n"
                                        + "节点三，付款。尽量走可留痕的转账，备注“%s+房源地址+月份租金”；不要用现金替房东垫付其他费用。"
                                        + "节点四，交接。水电气读数、家电清单、钥匙数量当面记录，拍照留存。\n\n"
                                        + "节点五，备案。大连实行房屋租赁登记备案，承租人可要求房东配合；涉及居住证、子女入学与公积金提取时，"
                                        + "备案记录是关键材料。节点六，入住。七天内再次核对水电扣费与网络开通情况，发现不符及时书面提出。",
                        d),
                        d + ",签约,备案,押金"
                };
            case 4:
                return new String[]{
                        "住在" + d + "，到软件园与青泥洼桥要多久",
                        "通勤参考",
                        "用地铁与公交两条路径估算 " + d + " 到两个就业中心的通勤时间，并给出换乘更少的居住选择。",
                        String.format(Locale.ROOT,
                                "%s到软件园：沿%s到%s站，再换乘公交或骑行，门到门大约 35-55 分钟；自驾走跨海大桥或西部通道，"
                                        + "早高峰多留 15 分钟。到青泥洼桥：%s可直达，通常 25-40 分钟，%s北部板块需要一次换乘。\n\n"
                                        + "如果每周到岗五天，建议把通勤控制在 45 分钟以内。%s与%s靠近地铁，换乘次数少；"
                                        + "%s租金更低，但通勤要多 15-20 分钟。\n\n"
                                        + "看房时不要只看地图直线距离，打开地图测一次早晚高峰的实际用时；平台房源详情里的地铁距离是步行距离，"
                                        + "可以与通勤时间一起作为判断依据。",
                        d, profile.metroLine, profile.metroStation, profile.metroLine, d, a0, a1, a2),
                        d + ",通勤,地铁,软件园"
                };
            default:
                return new String[]{
                        d + "租金行情：近 12 个月走势与在租结构",
                        "市场行情",
                        "复盘 " + d + " 近 12 个月的租金与挂牌量变化，解释涨跌背后的房源结构原因。",
                        String.format(Locale.ROOT,
                                "近 12 个月，%s住宅租金整体在 %d-%d 元/月之间波动，涨跌幅控制在个位数。"
                                        + "新增挂牌集中在%s与%s，改善型房源占比上升，拉高了套均租金，但同户型单价并没有明显上涨。\n\n"
                                        + "从在租结构看，一居约占三成、两居约四成、三居及以上约三成；地铁 500 米内的房源平均比同板块远地铁房源"
                                        + "贵 200-400 元。二手挂牌均价约 %d 元/㎡，租金回报率在 2.2-2.8 之间，投资客占比不高。\n\n"
                                        + "对租客的启示是：避开毕业季与春节后两个高峰，议价空间通常更大；对房东的启示是："
                                        + "把房源信息写完整、及时回复预约，比单纯降价更有效。",
                        d, rent - 300, rent + 600, a0, a1, price),
                        d + ",行情,租金,走势"
                };
        }
    }

    private String[][] citywideArticles() {
        return new String[][]{
                {
                        "大连 8 个区域租金梯度：一张表看懂住哪儿更划算",
                        "市场行情",
                        "把中山、西岗、沙河口、甘井子、高新、金州、旅顺与开发区放在同一张租金坐标里比较。",
                        "按 2026 年 11 月的在租样本，大连住宅租金大致呈“高新与中山高、甘井子与金州低”的梯度。"
                                + "高新园区套均约 2900 元，中山区约 3200 元，沙河口区约 3000 元，西岗区约 2800 元，"
                                + "甘井子区约 2300 元，开发区约 1900 元，金州区约 1800 元，旅顺口区约 1500 元。\n\n"
                                + "同样是两居，高新园区软件园周边比甘井子华南贵 600-900 元，差价主要来自产业与高校的通勤需求；"
                                + "中山区东港的海景溢价更明显，同面积可能高出 1000 元以上。旅顺与金州的价格优势最大，"
                                + "但通勤时间也更长。\n\n"
                                + "选区域时建议按“通勤上限 → 租金预算 → 生活配套”排序：先把单程控制在 45 分钟内，"
                                + "再在预算内比较小区房龄与电梯，最后才看装修风格。",
                        "区域,租金,对比,行情"
                },
                {
                        "从看房到入住：7 步清单与 12 个要问清的问题",
                        "租房指南",
                        "把一次完整的租房拆成 7 步，附上 12 个必须当面问清的问题，照着做能少踩很多坑。",
                        "第 1 步，定预算与通勤上限；第 2 步，在平台上按区域、租金、户型筛选并收藏；"
                                + "第 3 步，预约看房，一次安排 2-3 套同板块房源；第 4 步，现场核对面积、采光、隔音与家电。\n\n"
                                + "第 5 步，谈价格与押付方式，确认物业费、取暖费、网络与保洁由谁承担；第 6 步，签合同并留存"
                                + "房东证件、房产证与付款凭证；第 7 步，交接水电读数、钥匙与家电清单，七天内完成复核。\n\n"
                                + "12 个要问清的问题包括：能否月付、押金退还条件、提前解约违约金、是否可转租、"
                                + "维修响应时间、是否可养宠、能否做饭、网络是否已入户、物业费标准、取暖费标准、"
                                + "水电是否民用价、以及房东是否配合办理租赁备案。",
                        "租房,流程,合同,清单"
                }
        };
    }

    // ==================== 行情 ====================
    private void seedMarket() {
        long nextId = nextId("market_stat");
        String[] districts = profiles.keySet().toArray(new String[0]);
        int index = 0;
        for (int d = 0; d < districts.length; d++) {
            DistrictProfile profile = profiles.get(districts[d]);
            for (int m = 0; m < 12; m++) {
                int year = 2025 + (11 + m) / 12;
                int month = (11 + m) % 12 + 1;
                String label = year + "-" + String.format(Locale.ROOT, "%02d", month);
                double wave = Math.sin((m + d) / 3.2);
                int price = (int) Math.round(profile.priceBase * (1 + 0.018 * wave) + (m - 6) * 28);
                int rent = (int) Math.round(profile.rentBase * (1 + 0.035 * wave) + (m - 6) * 9);
                int listing = 260 + d * 55 + (m % 5) * 45;
                jdbc.update("INSERT INTO market_stat (id,district,month,avg_unit_price,rent_avg,listing_count)"
                                + " VALUES (?,?,?,?,?,?)",
                        nextId + index, districts[d], label, price, rent, listing);
                index++;
            }
        }
        log.info("行情序列写入 {} 条", index);
    }

    private void seedPois() {
        long nextId = nextId("poi");
        Object[][] pois = {
                {"青泥洼桥地铁站", "交通", "中山区", 38.9160, 121.6320, "2 号线与商圈换乘"},
                {"东港音乐喷泉", "地标", "中山区", 38.9230, 121.6630, "东港晚间人流集中"},
                {"大连森林动物园", "景区", "西岗区", 38.8810, 121.6080, "滨海路西段"},
                {"傅家庄海滨浴场", "景区", "西岗区", 38.8580, 121.6130, "夏季游泳与散步"},
                {"星海湾跨海大桥", "地标", "沙河口区", 38.8760, 121.5750, "夜景与跑步路线"},
                {"西安路地铁站", "交通", "沙河口区", 38.9060, 121.5820, "1、2 号线换乘"},
                {"和平广场", "商圈", "沙河口区", 38.8890, 121.5860, "影院与餐饮集中"},
                {"黑石礁公园", "公园", "沙河口区", 38.8720, 121.5570, "海边礁石与高校圈"},
                {"大连医科大学附属二院", "医院", "沙河口区", 38.8730, 121.5720, "三甲综合医院"},
                {"华南万象汇", "商圈", "甘井子区", 38.9730, 121.5860, "华南板块商业中心"},
                {"泉水湿地公园", "公园", "甘井子区", 38.9950, 121.5990, "北部大型社区公园"},
                {"大连湾客运站", "交通", "甘井子区", 39.0170, 121.6570, "客运与轮渡"},
                {"甘井子区人民医院", "医院", "甘井子区", 38.9530, 121.5720, "区域综合医院"},
                {"七贤岭地铁站", "交通", "高新园区", 38.8690, 121.5340, "软件园通勤主站"},
                {"大连软件园二期", "产业园", "高新园区", 38.8660, 121.5290, "软件与信息服务"},
                {"小平岛中心广场", "商圈", "高新园区", 38.8420, 121.5130, "滨海商业与餐饮"},
                {"龙王塘樱花园", "公园", "高新园区", 38.8210, 121.4410, "春季赏樱"},
                {"高新中心小学", "学校", "高新园区", 38.8740, 121.5380, "公办小学"},
                {"金州火车站", "交通", "金州区", 39.0930, 121.7320, "普速与城际"},
                {"金州新玛特", "商圈", "金州区", 39.0910, 121.7180, "老城商业中心"},
                {"大黑山风景区", "景区", "金州区", 39.1030, 121.8130, "登山与秋景"},
                {"金石滩黄金海岸", "景区", "金州区", 39.0740, 122.0170, "滨海浴场"},
                {"旅顺火车站", "交通", "旅顺口区", 38.8120, 121.2620, "旅顺老站"},
                {"旅顺口区人民医院", "医院", "旅顺口区", 38.8160, 121.2700, "区域综合医院"},
                {"太阳沟历史街区", "景区", "旅顺口区", 38.8220, 121.2810, "近代建筑群"},
                {"白玉山景区", "景区", "旅顺口区", 38.8270, 121.2760, "俯瞰旅顺港"},
                {"世界和平公园", "公园", "旅顺口区", 38.7980, 121.3020, "滨海公园"},
                {"开发区安盛购物广场", "商圈", "开发区", 39.0520, 121.7890, "开发区商业中心"},
                {"小窑湾海滨公园", "公园", "开发区", 39.0810, 121.8760, "滨海步道"},
                {"双D港地铁站", "交通", "开发区", 39.0610, 121.8260, "3 号线站点"},
                {"大连大学", "高校", "开发区", 39.0930, 121.8120, "综合大学"},
                {"童牛岭风景区", "景区", "开发区", 39.0630, 121.8010, "山体公园"}
        };
        for (int i = 0; i < pois.length; i++) {
            jdbc.update("INSERT INTO poi (id,name,type,district,lat,lng,remark) VALUES (?,?,?,?,?,?,?)",
                    nextId + i, pois[i][0], pois[i][1], pois[i][2],
                    BigDecimal.valueOf((Double) pois[i][3]), BigDecimal.valueOf((Double) pois[i][4]), pois[i][5]);
        }
        log.info("POI 补充 {} 条", pois.length);
    }

    // ==================== 租客与交易 ====================
    private void seedTenants() {
        long need = 50 - count("tenant_user");
        if (need <= 0) {
            return;
        }
        long nextId = nextId("tenant_user");
        String hash = passwordEncoder.encode("123456");
        String[] surnames = {"赵", "钱", "孙", "李", "周", "吴", "郑", "王", "冯", "陈",
                "蒋", "沈", "韩", "杨", "朱", "秦", "许", "何", "吕", "施",
                "张", "孔", "曹", "严"};
        String[] givens = {"一诺", "子涵", "浩然", "雨桐", "思远", "嘉禾", "若溪", "明轩", "欣然", "宇航",
                "佳怡", "文博", "静怡", "泽宇", "梦琪", "俊杰", "诗涵", "天佑", "雅静", "晨曦"};
        for (int i = 0; i < need; i++) {
            int no = (int) (5 + i);
            String nickname = surnames[(no * 7) % surnames.length] + givens[(no * 11) % givens.length];
            jdbc.update("INSERT INTO tenant_user (id,username,password,nickname,email,phone,avatar,status)"
                            + " VALUES (?,?,?,?,?,?,'',1)",
                    nextId + i, String.format(Locale.ROOT, "user%03d", no), hash, nickname,
                    String.format(Locale.ROOT, "user%03d@yueju.cn", no),
                    "139" + String.format(Locale.ROOT, "%08d", 20000000 + no * 173));
        }
        log.info("租客账号补足到 50 个（新增 {}）", need);
    }

    private void seedOrders() {
        long need = 60 - count("rent_order");
        if (need <= 0) {
            return;
        }
        List<HouseRow> houseRows = loadHouseRows();
        long nextId = nextId("rent_order");
        String[] remarks = {"周末看房后确定，希望月底入住", "公司通勤，优先地铁沿线", "两人合住，需要第二张书桌",
                "预算有限，接受简装", "看重采光与安静", "短租三个月，后续可能续租"};
        for (int i = 0; i < need; i++) {
            long id = nextId + i;
            HouseRow house = houseRows.get((int) (i * 3) % houseRows.size());
            int months = new int[]{3, 6, 12, 12, 6}[i % 5];
            int status = new int[]{3, 3, 4, 2, 1, 3, 4, 5}[i % 8];
            LocalDate start = LocalDate.of(2026, 6, 1).plusDays(i * 4L);
            long total = (long) house.rent * months + house.rent;
            jdbc.update("INSERT INTO rent_order (id,order_no,user_id,house_id,start_date,months,monthly_rent,"
                            + "deposit_amount,total_amount,status,remark,create_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, "YJ2026" + String.format(Locale.ROOT, "%04d", id), 1 + (i % 50), house.id,
                    Date.valueOf(start), months, house.rent, house.rent, total, status,
                    remarks[i % remarks.length],
                    Timestamp.valueOf(LocalDateTime.of(2026, 11, 1, 9, 0).plusDays(i % 25)));
        }
        log.info("订单补足到 60 笔（新增 {}）", need);
    }

    private void seedViewings() {
        long need = 60 - count("viewing_appointment");
        if (need <= 0) {
            return;
        }
        List<HouseRow> houseRows = loadHouseRows();
        List<Map<String, Object>> tenants = jdbc.queryForList(
                "SELECT id, nickname, phone FROM tenant_user ORDER BY id");
        long nextId = nextId("viewing_appointment");
        String[] slots = {"09:30-10:30", "11:00-12:00", "14:00-15:00", "16:30-17:30", "19:00-20:00"};
        for (int i = 0; i < need; i++) {
            long id = nextId + i;
            HouseRow house = houseRows.get((int) (i * 5) % houseRows.size());
            Map<String, Object> tenant = tenants.get(i % tenants.size());
            String name = String.valueOf(value(tenant, "nickname", "NICKNAME"));
            String phone = String.valueOf(value(tenant, "phone", "PHONE"));
            LocalDate visit = LocalDate.of(2026, 11, 2).plusDays(i % 26);
            jdbc.update("INSERT INTO viewing_appointment (id,user_id,house_id,name,phone,visit_date,time_slot,"
                            + "status,remark,create_time) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    id, 1 + (i % 50), house.id, name, phone, Date.valueOf(visit), slots[i % slots.length],
                    1 + (i % 4), i % 3 == 0 ? "希望看两套同小区房源" : "到小区门口电话联系",
                    Timestamp.valueOf(LocalDateTime.of(2026, 10, 28, 10, 0).plusDays(i % 28)));
        }
        log.info("预约补足到 60 条（新增 {}）", need);
    }

    private void seedComments() {
        long need = 60 - count("house_comment");
        if (need <= 0) {
            return;
        }
        List<HouseRow> houseRows = loadHouseRows();
        long nextId = nextId("house_comment");
        String[] templates = {
                "看房时房东把费用讲得很清楚，房子和照片一致。",
                "采光比预期好，楼下生活方便，晚上也安静。",
                "地铁距离真实，走路几分钟就到，通勤省心。",
                "装修不算新，但家电都能用，性价比可以。",
                "小区环境不错，物业响应快，适合长住。",
                "房间收纳做得好，两个人住也不拥挤。"
        };
        for (int i = 0; i < need; i++) {
            long id = nextId + i;
            HouseRow house = houseRows.get((int) (i * 7) % houseRows.size());
            String content = templates[i % templates.length] + "（" + house.title + "）";
            jdbc.update("INSERT INTO house_comment (id,user_id,house_id,content,score,is_show,create_time)"
                            + " VALUES (?,?,?,?,?,1,?)",
                    id, 1 + (i % 50), house.id, content, i % 4 == 0 ? 4 : 5,
                    Timestamp.valueOf(LocalDateTime.of(2026, 9, 20, 18, 0).plusDays(i % 60)));
        }
        log.info("评价补足到 60 条（新增 {}）", need);
    }

    private void seedDemands() {
        long need = 50 - count("rental_demand");
        if (need <= 0) {
            return;
        }
        long nextId = nextId("rental_demand");
        String[] districts = profiles.keySet().toArray(new String[0]);
        String[] layouts = {"1室1厅", "2室1厅", "2室2厅", "3室1厅"};
        String[] remarks = {"希望月底前入住，可接受简装", "两人合租，预算可小浮", "通勤软件园，优先地铁",
                "需要独立卫浴", "长租一年以上，要求可做饭"};
        for (int i = 0; i < need; i++) {
            long id = nextId + i;
            String district = districts[i % districts.length];
            int budget = 1600 + (i * 90) % 2600;
            jdbc.update("INSERT INTO rental_demand (id,user_id,demand_type,district,layout,budget_min,budget_max,"
                            + "move_in_date,contact,phone,remark,status,create_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, 1 + (i % 50), i % 4 == 0 ? "合租" : "整租", district, layouts[i % layouts.length],
                    Math.max(800, budget - 400), budget, Date.valueOf(LocalDate.of(2026, 12, 1).plusDays(i % 40)),
                    "高女士", "139" + String.format(Locale.ROOT, "%08d", 30000000 + i * 271),
                    remarks[i % remarks.length], 1 + (i % 3),
                    Timestamp.valueOf(LocalDateTime.of(2026, 11, 5, 9, 0).plusDays(i % 20)));
        }
        log.info("求租需求补足到 50 条（新增 {}）", need);
    }

    private void seedFavorites() {
        long need = 60 - count("favorite");
        if (need <= 0) {
            return;
        }
        List<HouseRow> houseRows = loadHouseRows();
        long nextId = nextId("favorite");
        int inserted = 0;
        int attempt = 0;
        while (inserted < need && attempt < need * 4) {
            long userId = 1 + (attempt % 50);
            HouseRow house = houseRows.get((int) ((attempt * 11) % houseRows.size()));
            Long exists = jdbc.queryForObject("SELECT COUNT(1) FROM favorite WHERE user_id=? AND house_id=?",
                    Long.class, userId, house.id);
            if (exists == null || exists == 0) {
                jdbc.update("INSERT INTO favorite (id,user_id,house_id,create_time) VALUES (?,?,?,?)",
                        nextId + inserted, userId, house.id,
                        Timestamp.valueOf(LocalDateTime.of(2026, 10, 15, 12, 0).plusDays(inserted % 30)));
                inserted++;
            }
            attempt++;
        }
        log.info("收藏补足完成（新增 {}）", inserted);
    }

    private List<HouseRow> loadHouseRows() {
        List<HouseRow> rows = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList("SELECT id, monthly_rent, district, community_id, title"
                + " FROM house WHERE status = 1 ORDER BY id")) {
            long id = ((Number) value(row, "id", "ID")).longValue();
            int rent = ((Number) value(row, "monthly_rent", "MONTHLY_RENT")).intValue();
            Object community = value(row, "community_id", "COMMUNITY_ID");
            Long communityId = community == null ? null : ((Number) community).longValue();
            rows.add(new HouseRow(id, rent, String.valueOf(value(row, "district", "DISTRICT")),
                    communityId, String.valueOf(value(row, "title", "TITLE"))));
        }
        return rows;
    }

    private Object value(Map<String, Object> row, String lower, String upper) {
        return row.containsKey(lower) ? row.get(lower) : row.get(upper);
    }

    private void refreshCommunityRent() {
        jdbc.update("UPDATE community c SET rent_avg = COALESCE((SELECT ROUND(AVG(h.monthly_rent))"
                + " FROM house h WHERE h.community_id = c.id AND h.status = 1), c.rent_avg)");
    }

    // ==================== 工具 ====================
    private long nextId(String table) {
        Long max = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return (max == null ? 0 : max) + 1;
    }

    private long count(String table) {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM " + table, Long.class);
        return value == null ? 0 : value;
    }

    // ==================== 内部数据结构 ====================
    private static class DistrictProfile {
        final String name;
        final String[] areas;
        final int priceBase;
        final int rentBase;
        final String metroLine;
        final String metroStation;
        final String vibe;
        final String cover;

        DistrictProfile(String name, String[] areas, int priceBase, int rentBase, String metroLine,
                        String metroStation, String vibe, String cover) {
            this.name = name;
            this.areas = areas;
            this.priceBase = priceBase;
            this.rentBase = rentBase;
            this.metroLine = metroLine;
            this.metroStation = metroStation;
            this.vibe = vibe;
            this.cover = cover;
        }
    }

    private static class CommunitySeed {
        final String name;
        final String district;
        final String area;
        final int buildYear;
        final int households;
        final int buildings;
        final String metroLine;
        final String metroStation;
        final int metroDistance;
        final String tags;
        Long id;
        double lat;
        double lng;

        CommunitySeed(String name, String district, String area, int buildYear, int households, int buildings,
                      String metroLine, String metroStation, int metroDistance, String tags) {
            this.name = name;
            this.district = district;
            this.area = area;
            this.buildYear = buildYear;
            this.households = households;
            this.buildings = buildings;
            this.metroLine = metroLine;
            this.metroStation = metroStation;
            this.metroDistance = metroDistance;
            this.tags = tags;
        }
    }

    private static class HouseRow {
        final long id;
        final int rent;
        final String district;
        final Long communityId;
        final String title;

        HouseRow(long id, int rent, String district, Long communityId, String title) {
            this.id = id;
            this.rent = rent;
            this.district = district;
            this.communityId = communityId;
            this.title = title;
        }
    }
}


