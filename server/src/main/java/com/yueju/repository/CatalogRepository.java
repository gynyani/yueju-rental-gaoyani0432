/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 小区、经纪人、资讯与行情数据访问：分页检索、详情聚合、行情序列
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
import com.yueju.model.Agent;
import com.yueju.model.Article;
import com.yueju.model.Community;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Repository
public class CatalogRepository {

    private static final RowMapper<Community> COMMUNITY_MAPPER = new BeanPropertyRowMapper<>(Community.class);
    private static final RowMapper<Agent> AGENT_MAPPER = new BeanPropertyRowMapper<>(Agent.class);
    private static final RowMapper<Article> ARTICLE_MAPPER = new BeanPropertyRowMapper<>(Article.class);

    private final JdbcTemplate jdbc;

    public CatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ==================== 小区 ====================
    public PageResult<Community> pageCommunities(String keyword, String district, String sort,
                                                 Integer status, long pageNum, long pageSize) {
        return pageCommunities(keyword, null, district, sort, status, pageNum, pageSize);
    }

    public PageResult<Community> pageCommunities(String keyword, String city, String district, String sort,
                                                 Integer status, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            where.append(" AND c.status = ? ");
            params.add(status);
        }
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            where.append(" AND c.city_code = ? ");
            params.add(city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (c.name LIKE ? OR c.area LIKE ? OR c.address LIKE ? OR c.tags LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 4; i++) {
                params.add(like);
            }
        }
        if (district != null && !district.isBlank() && !"全部".equals(district)) {
            where.append(" AND c.district = ? ");
            params.add(district.trim());
        }
        Long total = jdbc.queryForObject("SELECT COUNT(1) FROM community c" + where, Long.class, params.toArray());
        int limit = (int) Math.min(pageSize, 60);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        String order = communityOrder(sort);
        String sql = "SELECT c.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.community_id = c.id AND h.status = 1)"
                + " AS house_count FROM community c LEFT JOIN city ci ON c.city_code = ci.code" + where + order + " LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        List<Community> list = jdbc.query(sql, COMMUNITY_MAPPER, params.toArray());
        return new PageResult<>(total == null ? 0 : total, pageNum, pageSize, list);
    }

    private String communityOrder(String sort) {
        if ("priceAsc".equals(sort)) {
            return " ORDER BY c.avg_unit_price ASC, c.id ASC ";
        }
        if ("priceDesc".equals(sort)) {
            return " ORDER BY c.avg_unit_price DESC, c.id ASC ";
        }
        if ("yearDesc".equals(sort)) {
            return " ORDER BY c.build_year DESC, c.id ASC ";
        }
        if ("yearAsc".equals(sort)) {
            return " ORDER BY c.build_year ASC, c.id ASC ";
        }
        return " ORDER BY house_count DESC, c.avg_unit_price DESC, c.id ASC ";
    }

    public Community findCommunity(Long id) {
        List<Community> list = jdbc.query("SELECT c.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.community_id = c.id"
                + " AND h.status = 1) AS house_count FROM community c LEFT JOIN city ci ON c.city_code = ci.code WHERE c.id = ?",
                COMMUNITY_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Community> featuredCommunities(int limit) {
        return featuredCommunities(limit, null);
    }

    public List<Community> featuredCommunities(int limit, String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.query("SELECT c.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.community_id = c.id"
                            + " AND h.status = 1) AS house_count FROM community c LEFT JOIN city ci ON c.city_code = ci.code"
                            + " WHERE c.status = 1 AND c.city_code = ? ORDER BY house_count DESC, c.avg_unit_price DESC LIMIT ?",
                    COMMUNITY_MAPPER, city, limit);
        }
        return jdbc.query("SELECT c.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.community_id = c.id"
                        + " AND h.status = 1) AS house_count FROM community c LEFT JOIN city ci ON c.city_code = ci.code"
                        + " WHERE c.status = 1 ORDER BY house_count DESC, c.avg_unit_price DESC LIMIT ?",
                COMMUNITY_MAPPER, limit);
    }

    public long countCommunities() {
        return countCommunities(null);
    }

    public long countCommunities(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            Long value = jdbc.queryForObject("SELECT COUNT(1) FROM community WHERE status = 1 AND city_code = ?",
                    Long.class, city);
            return value == null ? 0 : value;
        }
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM community WHERE status = 1", Long.class);
        return value == null ? 0 : value;
    }

    public void updateCommunity(Community community) {
        jdbc.update("UPDATE community SET name=?, city_code=?, district=?, area=?, address=?, build_year=?, building_count=?,"
                        + " household_count=?, green_rate=?, parking_rate=?, property_fee=?, developer=?,"
                        + " property_company=?, avg_unit_price=?, metro_line=?, metro_station=?, metro_distance=?,"
                        + " tags=?, intro=?, cover_img=? WHERE id=?",
                community.getName(), community.getCityCode() == null ? "dalian" : community.getCityCode(),
                community.getDistrict(), community.getArea(), community.getAddress(),
                community.getBuildYear(), community.getBuildingCount(), community.getHouseholdCount(),
                community.getGreenRate(), community.getParkingRate(), community.getPropertyFee(),
                community.getDeveloper(), community.getPropertyCompany(), community.getAvgUnitPrice(),
                community.getMetroLine(), community.getMetroStation(), community.getMetroDistance(),
                community.getTags(), community.getIntro(), community.getCoverImg(), community.getId());
    }

    public void updateCommunityStatus(Long id, Integer status) {
        jdbc.update("UPDATE community SET status = ? WHERE id = ?", status, id);
    }

    // ==================== 经纪人 ====================
    public PageResult<Agent> pageAgents(String keyword, String district, Integer status,
                                        long pageNum, long pageSize) {
        return pageAgents(keyword, null, district, status, pageNum, pageSize);
    }

    public PageResult<Agent> pageAgents(String keyword, String city, String district, Integer status,
                                        long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            where.append(" AND a.status = ? ");
            params.add(status);
        }
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            where.append(" AND a.city_code = ? ");
            params.add(city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (a.name LIKE ? OR a.agency LIKE ? OR a.tags LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 3; i++) {
                params.add(like);
            }
        }
        if (district != null && !district.isBlank() && !"全部".equals(district)) {
            where.append(" AND a.district = ? ");
            params.add(district.trim());
        }
        Long total = jdbc.queryForObject("SELECT COUNT(1) FROM agent a" + where, Long.class, params.toArray());
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        int limit = (int) Math.min(pageSize, 60);
        String sql = "SELECT a.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.agent_id = a.id AND h.status = 1)"
                + " AS house_count FROM agent a LEFT JOIN city ci ON a.city_code = ci.code" + where
                + " ORDER BY a.rating DESC, a.deals DESC, a.id ASC LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        List<Agent> list = jdbc.query(sql, AGENT_MAPPER, params.toArray());
        return new PageResult<>(total == null ? 0 : total, pageNum, pageSize, list);
    }

    public Agent findAgent(Long id) {
        List<Agent> list = jdbc.query("SELECT a.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.agent_id = a.id"
                + " AND h.status = 1) AS house_count FROM agent a LEFT JOIN city ci ON a.city_code = ci.code WHERE a.id = ?",
                AGENT_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Agent> topAgents(int limit) {
        return topAgents(limit, null);
    }

    public List<Agent> topAgents(int limit, String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.query("SELECT a.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.agent_id = a.id AND h.status = 1)"
                            + " AS house_count FROM agent a LEFT JOIN city ci ON a.city_code = ci.code"
                            + " WHERE a.status = 1 AND a.city_code = ? ORDER BY a.rating DESC, a.deals DESC LIMIT ?",
                    AGENT_MAPPER, city, limit);
        }
        return jdbc.query("SELECT a.*, ci.name AS city_name, (SELECT COUNT(1) FROM house h WHERE h.agent_id = a.id AND h.status = 1)"
                        + " AS house_count FROM agent a LEFT JOIN city ci ON a.city_code = ci.code"
                        + " WHERE a.status = 1 ORDER BY a.rating DESC, a.deals DESC LIMIT ?",
                AGENT_MAPPER, limit);
    }

    public long countAgents() {
        return countAgents(null);
    }

    public long countAgents(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            Long value = jdbc.queryForObject("SELECT COUNT(1) FROM agent WHERE status = 1 AND city_code = ?",
                    Long.class, city);
            return value == null ? 0 : value;
        }
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM agent WHERE status = 1", Long.class);
        return value == null ? 0 : value;
    }

    // ==================== 资讯 ====================
    public PageResult<Article> pageArticles(String category, String keyword, long pageNum, long pageSize) {
        return pageArticles(category, null, keyword, pageNum, pageSize);
    }

    public PageResult<Article> pageArticles(String category, String city, String keyword, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE a.status = 1 ");
        List<Object> params = new ArrayList<>();
        if (category != null && !category.isBlank() && !"全部".equals(category)) {
            where.append(" AND a.category = ? ");
            params.add(category.trim());
        }
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            where.append(" AND a.city_code = ? ");
            params.add(city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (a.title LIKE ? OR a.summary LIKE ? OR a.tags LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 3; i++) {
                params.add(like);
            }
        }
        Long total = jdbc.queryForObject("SELECT COUNT(1) FROM article a" + where, Long.class, params.toArray());
        int limit = (int) Math.min(pageSize, 30);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        params.add(limit);
        params.add(offset);
        List<Article> list = jdbc.query("SELECT a.*, ci.name AS city_name FROM article a"
                + " LEFT JOIN city ci ON a.city_code = ci.code" + where
                + " ORDER BY a.publish_time DESC, a.id DESC LIMIT ? OFFSET ?", ARTICLE_MAPPER, params.toArray());
        return new PageResult<>(total == null ? 0 : total, pageNum, pageSize, list);
    }

    public Article findArticle(Long id) {
        List<Article> list = jdbc.query("SELECT a.*, ci.name AS city_name FROM article a"
                + " LEFT JOIN city ci ON a.city_code = ci.code WHERE a.id = ?", ARTICLE_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Article> relatedArticles(String category, Long excludeId, int limit) {
        return jdbc.query("SELECT * FROM article WHERE status = 1 AND category = ? AND id <> ?"
                + " ORDER BY publish_time DESC LIMIT ?", ARTICLE_MAPPER, category, excludeId, limit);
    }

    public List<Article> latestArticles(int limit) {
        return latestArticles(limit, null);
    }

    public List<Article> latestArticles(int limit, String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.query("SELECT a.*, ci.name AS city_name FROM article a LEFT JOIN city ci ON a.city_code = ci.code"
                            + " WHERE a.status = 1 AND a.city_code = ? ORDER BY a.publish_time DESC, a.id DESC LIMIT ?",
                    ARTICLE_MAPPER, city, limit);
        }
        return jdbc.query("SELECT a.*, ci.name AS city_name FROM article a LEFT JOIN city ci ON a.city_code = ci.code"
                        + " WHERE a.status = 1 ORDER BY a.publish_time DESC, a.id DESC LIMIT ?",
                ARTICLE_MAPPER, limit);
    }

    public void incrementArticleViews(Long id) {
        jdbc.update("UPDATE article SET views = COALESCE(views, 0) + 1 WHERE id = ?", id);
    }

    public long countArticles() {
        return countArticles(null);
    }

    public long countArticles(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            Long value = jdbc.queryForObject("SELECT COUNT(1) FROM article WHERE status = 1 AND city_code = ?",
                    Long.class, city);
            return value == null ? 0 : value;
        }
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM article WHERE status = 1", Long.class);
        return value == null ? 0 : value;
    }

    public PageResult<Article> pageArticlesAdmin(String category, String keyword, Integer status,
                                                 long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (category != null && !category.isBlank() && !"全部".equals(category)) {
            where.append(" AND a.category = ? ");
            params.add(category.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (a.title LIKE ? OR a.author LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null) {
            where.append(" AND a.status = ? ");
            params.add(status);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(1) FROM article a" + where, Long.class, params.toArray());
        int limit = (int) Math.min(pageSize, 30);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        params.add(limit);
        params.add(offset);
        List<Article> list = jdbc.query("SELECT * FROM article a" + where
                + " ORDER BY a.publish_time DESC, a.id DESC LIMIT ? OFFSET ?", ARTICLE_MAPPER, params.toArray());
        return new PageResult<>(total == null ? 0 : total, pageNum, pageSize, list);
    }

    public void updateArticleStatus(Long id, Integer status) {
        jdbc.update("UPDATE article SET status = ? WHERE id = ?", status, id);
    }

    public void deleteArticle(Long id) {
        jdbc.update("DELETE FROM article WHERE id = ?", id);
    }

    public void updateAgentStatus(Long id, Integer status) {
        jdbc.update("UPDATE agent SET status = ? WHERE id = ?", status, id);
    }

    public List<String> articleCategories() {
        return articleCategories(null);
    }

    public List<String> articleCategories(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.queryForList("SELECT category FROM article WHERE status = 1 AND city_code = ?"
                    + " GROUP BY category ORDER BY COUNT(1) DESC", String.class, city);
        }
        return jdbc.queryForList("SELECT category FROM article WHERE status = 1 GROUP BY category"
                + " ORDER BY COUNT(1) DESC", String.class);
    }

    // ==================== 行情 ====================
    public Map<String, Object> marketOverview() {
        return marketOverview(null);
    }

    public Map<String, Object> marketOverview(String cityCode) {
        boolean scoped = cityCode != null && !cityCode.isBlank() && !"all".equals(cityCode);
        List<Map<String, Object>> rows = scoped
                ? jdbc.queryForList("SELECT * FROM market_stat WHERE city_code = ? ORDER BY month ASC", cityCode)
                : jdbc.queryForList("SELECT * FROM market_stat ORDER BY month ASC");
        Map<String, Map<String, Object>> months = new TreeMap<>();
        Map<String, List<Map<String, Object>>> byDistrict = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String month = String.valueOf(row.get("MONTH") != null ? row.get("MONTH") : row.get("month"));
            String district = String.valueOf(row.get("DISTRICT") != null ? row.get("DISTRICT") : row.get("district"));
            int price = toInt(row.get("AVG_UNIT_PRICE") != null ? row.get("AVG_UNIT_PRICE") : row.get("avg_unit_price"));
            int rent = toInt(row.get("RENT_AVG") != null ? row.get("RENT_AVG") : row.get("rent_avg"));
            int listing = toInt(row.get("LISTING_COUNT") != null ? row.get("LISTING_COUNT") : row.get("listing_count"));

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("month", month);
            point.put("price", price);
            point.put("rent", rent);
            point.put("listing", listing);
            byDistrict.computeIfAbsent(district, key -> new ArrayList<>()).add(point);

            Map<String, Object> cityPoint = months.computeIfAbsent(month, key -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("month", key);
                item.put("priceSum", 0);
                item.put("rentSum", 0);
                item.put("count", 0);
                return item;
            });
            cityPoint.put("priceSum", toInt(cityPoint.get("priceSum")) + price);
            cityPoint.put("rentSum", toInt(cityPoint.get("rentSum")) + rent);
            cityPoint.put("count", toInt(cityPoint.get("count")) + 1);
            cityPoint.put("listingSum", toInt(cityPoint.get("listingSum")) + listing);
        }

        List<Map<String, Object>> cityTrend = new ArrayList<>();
        for (Map<String, Object> point : months.values()) {
            int count = Math.max(1, toInt(point.get("count")));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", point.get("month"));
            item.put("price", toInt(point.get("priceSum")) / count);
            item.put("rent", toInt(point.get("rentSum")) / count);
            item.put("listing", toInt(point.get("listingSum")));
            cityTrend.add(item);
        }

        List<Map<String, Object>> districts = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : byDistrict.entrySet()) {
            List<Map<String, Object>> series = entry.getValue();
            Map<String, Object> last = series.isEmpty() ? null : series.get(series.size() - 1);
            Map<String, Object> first = series.isEmpty() ? null : series.get(0);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", entry.getKey());
            item.put("avgPrice", last == null ? 0 : last.get("price"));
            item.put("rentAvg", last == null ? 0 : last.get("rent"));
            item.put("listing", last == null ? 0 : last.get("listing"));
            int delta = 0;
            if (first != null && last != null && toInt(first.get("rent")) > 0) {
                double change = (toInt(last.get("rent")) - toInt(first.get("rent"))) * 1.0
                        / toInt(first.get("rent"));
                delta = (int) Math.round(change * 100);
            }
            item.put("rentChange", delta);
            item.put("trend", series);
            districts.add(item);
        }
        districts.sort((a, b) -> toInt(b.get("avgPrice")) - toInt(a.get("avgPrice")));

        Long houseCount = scoped
                ? jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE status = 1 AND city_code = ?", Long.class, cityCode)
                : jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE status = 1", Long.class);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("months", cityTrend);
        result.put("districts", districts);
        Map<String, Object> city = new LinkedHashMap<>();
        Map<String, Object> latest = cityTrend.isEmpty() ? null : cityTrend.get(cityTrend.size() - 1);
        city.put("avgPrice", latest == null ? 0 : latest.get("price"));
        city.put("rentAvg", latest == null ? 0 : latest.get("rent"));
        city.put("month", latest == null ? "" : latest.get("month"));
        city.put("onlineHouses", houseCount == null ? 0 : houseCount);
        city.put("communities", countCommunities(scoped ? cityCode : null));
        city.put("cityCode", scoped ? cityCode : "all");
        result.put("city", city);
        return result;
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }
}
