/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源数据访问：动态筛选、分页、相似房源、AI 候选池
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
import com.yueju.mapper.HouseSearchMapper;
import com.yueju.model.House;
import com.yueju.model.HouseType;
import com.yueju.model.Poi;
import com.yueju.util.JdbcKeyUtil;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class HouseRepository {

    private static final RowMapper<House> HOUSE_MAPPER = new BeanPropertyRowMapper<>(House.class);
    private static final RowMapper<HouseType> TYPE_MAPPER = new BeanPropertyRowMapper<>(HouseType.class);
    private static final RowMapper<Poi> POI_MAPPER = new BeanPropertyRowMapper<>(Poi.class);

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final HouseSearchMapper houseSearchMapper;

    public HouseRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc,
                           HouseSearchMapper houseSearchMapper) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
        this.houseSearchMapper = houseSearchMapper;
    }

    public PageResult<House> page(String keyword, String city, String district, Integer roomCount,
                                  Integer minRent, Integer maxRent, String metro, String tag,
                                  Long typeId, Long communityId, String orientation,
                                  String decoration, Integer elevator, Integer status, String sort,
                                  long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        appendFilters(where, params, keyword, city, district, roomCount, minRent, maxRent, metro, tag,
                typeId, communityId, orientation, decoration, elevator, status);

        long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM house h" + where, params, Long.class);
        int limit = (int) Math.min(pageSize, 100);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        params.put("limit", limit);
        params.put("offset", offset);

        String order = orderBy(sort);
        String sql = "SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " LEFT JOIN community c ON h.community_id = c.id"
                + " LEFT JOIN agent a ON h.agent_id = a.id"
                + " LEFT JOIN city ci ON h.city_code = ci.code"
                + where + order + " LIMIT :limit OFFSET :offset";
        List<House> list = namedJdbc.query(sql, params, HOUSE_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    /**
     * 门户列表走 MyBatis 动态 SQL：全国城市 + 关键词 + 区域 + 租金 + 地铁 + 标签 + 排序。
     */
    // 【答辩 Q2｜分页的两个关键数字】
    // limit = 每页几条（前端 9 条，这里再卡 100 上限）；offset = (pageNum - 1) * pageSize，第 1 页 0、第 2 页 9。
    // 先 count 拿总数（前端据此算总页数），再 search 拿当页数据。
    // 两条 SQL 共用 HouseSearchMapper 里同一段 WHERE 常量，保证“总数”和“列表”口径一致，不会总数 20、列表 18。
    public PageResult<House> searchPage(String city, String keyword, String district, Integer roomCount,
                                        Integer minRent, Integer maxRent, String metro, String tag,
                                        Long typeId, Long communityId, String orientation,
                                        String decoration, Integer elevator, String sort,
                                        long pageNum, long pageSize) {
        int limit = (int) Math.min(pageSize, 100);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        long total = houseSearchMapper.count(city, keyword, district, roomCount, minRent, maxRent, metro, tag,
                typeId, communityId, orientation, decoration, elevator, House.STATUS_ONLINE);
        List<House> list = houseSearchMapper.search(city, keyword, district, roomCount, minRent, maxRent, metro,
                tag, typeId, communityId, orientation, decoration, elevator, House.STATUS_ONLINE,
                sort, offset, limit);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    private void appendFilters(StringBuilder where, Map<String, Object> params, String keyword, String city,
                               String district, Integer roomCount, Integer minRent, Integer maxRent, String metro,
                               String tag, Long typeId, Long communityId, String orientation, String decoration,
                               Integer elevator, Integer status) {
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (h.title LIKE :kw OR h.district LIKE :kw OR h.street LIKE :kw")
                    .append(" OR h.tags LIKE :kw OR h.metro_station LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            where.append(" AND h.city_code = :city ");
            params.put("city", city.trim());
        }
        if (district != null && !district.isBlank() && !"全部".equals(district)) {
            where.append(" AND h.district = :district ");
            params.put("district", district.trim());
        }
        if (roomCount != null && roomCount > 0) {
            where.append(" AND h.room_count = :roomCount ");
            params.put("roomCount", roomCount);
        }
        if (minRent != null) {
            where.append(" AND h.monthly_rent >= :minRent ");
            params.put("minRent", minRent);
        }
        if (maxRent != null) {
            where.append(" AND h.monthly_rent <= :maxRent ");
            params.put("maxRent", maxRent);
        }
        if (metro != null && !metro.isBlank()) {
            where.append(" AND h.metro_line LIKE :metro ");
            params.put("metro", "%" + metro.trim() + "%");
        }
        if (tag != null && !tag.isBlank()) {
            where.append(" AND h.tags LIKE :tag ");
            params.put("tag", "%" + tag.trim() + "%");
        }
        if (typeId != null) {
            where.append(" AND h.type_id = :typeId ");
            params.put("typeId", typeId);
        }
        if (communityId != null) {
            where.append(" AND h.community_id = :communityId ");
            params.put("communityId", communityId);
        }
        if (orientation != null && !orientation.isBlank()) {
            where.append(" AND h.orientation LIKE :orientation ");
            params.put("orientation", "%" + orientation.trim() + "%");
        }
        if (decoration != null && !decoration.isBlank()) {
            where.append(" AND h.decoration = :decoration ");
            params.put("decoration", decoration.trim());
        }
        if (elevator != null) {
            where.append(" AND h.elevator = :elevator ");
            params.put("elevator", elevator);
        }
        if (status != null) {
            where.append(" AND h.status = :status ");
            params.put("status", status);
        }
    }

    private String orderBy(String sort) {
        if (sort == null) {
            return " ORDER BY h.featured DESC, (h.cover_img IS NULL) ASC, h.publish_time DESC, h.id ASC ";
        }
        switch (sort) {
            case "price_asc":
            case "rentAsc":
                return " ORDER BY h.monthly_rent ASC, h.id ASC ";
            case "price_desc":
            case "rentDesc":
                return " ORDER BY h.monthly_rent DESC, h.id ASC ";
            case "area_desc":
            case "areaDesc":
                return " ORDER BY h.area DESC, h.id ASC ";
            case "newest":
            case "latest":
                return " ORDER BY (h.cover_img IS NULL) ASC, h.publish_time DESC, h.id ASC ";
            case "popular":
                return " ORDER BY h.featured DESC, (h.cover_img IS NULL) ASC, h.id ASC ";
            default:
                return " ORDER BY h.featured DESC, (h.cover_img IS NULL) ASC, h.publish_time DESC, h.id ASC ";
        }
    }

    public House findById(Long id) {
        List<House> list = jdbc.query(
                "SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " LEFT JOIN city ci ON h.city_code = ci.code WHERE h.id = ?",
                HOUSE_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<House> findFeatured(int limit) {
        return findFeatured(limit, null);
    }

    public List<House> findFeatured(int limit, String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                            + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                            + " LEFT JOIN community c ON h.community_id = c.id"
                            + " LEFT JOIN agent a ON h.agent_id = a.id"
                            + " LEFT JOIN city ci ON h.city_code = ci.code"
                            + " WHERE h.status = 1 AND h.featured = 1 AND h.city_code = ?"
                            + " ORDER BY h.publish_time DESC LIMIT ?",
                    HOUSE_MAPPER, city, limit);
        }
        return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " LEFT JOIN city ci ON h.city_code = ci.code"
                        + " WHERE h.status = 1 AND h.featured = 1 ORDER BY h.publish_time DESC LIMIT ?",
                HOUSE_MAPPER, limit);
    }

    public List<House> findByCity(String city, int limit) {
        return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " LEFT JOIN city ci ON h.city_code = ci.code"
                        + " WHERE h.status = 1 AND h.city_code = ? ORDER BY h.featured DESC, h.publish_time DESC LIMIT ?",
                HOUSE_MAPPER, city, limit);
    }

    public List<House> findByCommunity(Long communityId, int limit) {
        return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " WHERE h.status = 1 AND h.community_id = ? ORDER BY h.featured DESC, h.monthly_rent ASC LIMIT ?",
                HOUSE_MAPPER, communityId, limit);
    }

    public List<House> findByAgent(Long agentId, int limit) {
        return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " WHERE h.status = 1 AND h.agent_id = ? ORDER BY h.featured DESC, h.monthly_rent ASC LIMIT ?",
                HOUSE_MAPPER, agentId, limit);
    }

    public List<House> findSimilar(Long id, String cityCode, String district, int monthlyRent, int limit) {
        return jdbc.query("SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                        + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                        + " LEFT JOIN community c ON h.community_id = c.id"
                        + " LEFT JOIN agent a ON h.agent_id = a.id"
                        + " LEFT JOIN city ci ON h.city_code = ci.code"
                        + " WHERE h.status = 1 AND h.id <> ? AND h.city_code = ?"
                        + " ORDER BY CASE WHEN h.district = ? THEN 0 ELSE 1 END, ABS(h.monthly_rent - ?) ASC, h.featured DESC LIMIT ?",
                HOUSE_MAPPER, id, cityCode, district, monthlyRent, limit);
    }

    public House findNeighbor(Long id, String cityCode, boolean next) {
        String base = "SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
                + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " LEFT JOIN community c ON h.community_id = c.id"
                + " LEFT JOIN agent a ON h.agent_id = a.id"
                + " LEFT JOIN city ci ON h.city_code = ci.code"
                + " WHERE h.status = 1 AND h.city_code = ? AND h.id " + (next ? "> ?" : "< ?")
                + " ORDER BY h.id " + (next ? "ASC" : "DESC") + " LIMIT 1";
        List<House> list = jdbc.query(base, HOUSE_MAPPER, cityCode, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<House> findForAdvisor(List<String> districts, int minRent, int maxRent,
                                     Integer minRooms, int limit) {
        StringBuilder sql = new StringBuilder("SELECT h.*, t.type_name, c.name AS community_name,"
                + " a.name AS agent_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " LEFT JOIN community c ON h.community_id = c.id"
                + " LEFT JOIN agent a ON h.agent_id = a.id WHERE h.status = 1"
                + " AND h.monthly_rent BETWEEN ? AND ?");
        List<Object> params = new ArrayList<>();
        params.add(minRent);
        params.add(maxRent);
        if (districts != null && !districts.isEmpty()) {
            sql.append(" AND h.district IN (");
            for (int i = 0; i < districts.size(); i++) {
                if (i > 0) {
                    sql.append(",");
                }
                sql.append("?");
                params.add(districts.get(i));
            }
            sql.append(")");
        }
        if (minRooms != null && minRooms > 0) {
            sql.append(" AND h.room_count >= ?");
            params.add(minRooms);
        }
        sql.append(" ORDER BY h.featured DESC, h.monthly_rent ASC LIMIT ?");
        params.add(limit);
        return jdbc.query(sql.toString(), HOUSE_MAPPER, params.toArray());
    }

    public List<House> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        StringBuilder sql = new StringBuilder("SELECT h.*, t.type_name, c.name AS community_name,"
                + " a.name AS agent_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " LEFT JOIN community c ON h.community_id = c.id"
                + " LEFT JOIN agent a ON h.agent_id = a.id WHERE h.id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sql.append(",");
            }
            sql.append("?");
        }
        sql.append(")");
        return jdbc.query(sql.toString(), HOUSE_MAPPER, ids.toArray());
    }

    public Long insert(House h) {
        String sql = "INSERT INTO house (type_id,community_id,agent_id,title,subtitle,district,street,address,layout,"
                + "room_count,hall_count,area,floor,total_floor,orientation,decoration,monthly_rent,deposit_rule,"
                + "service_fee,metro_line,metro_station,metro_distance,tags,cover_img,gallery,intro,highlights,"
                + "lat,lng,elevator,status,featured,publish_time,available_date,city_code)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, h.getTypeId() == null ? 1L : h.getTypeId());
            setNullableLong(ps, 2, h.getCommunityId());
            setNullableLong(ps, 3, h.getAgentId());
            ps.setString(4, h.getTitle());
            ps.setString(5, h.getSubtitle());
            ps.setString(6, h.getDistrict());
            ps.setString(7, h.getStreet());
            ps.setString(8, h.getAddress());
            ps.setString(9, h.getLayout());
            ps.setInt(10, h.getRoomCount() == null ? 1 : h.getRoomCount());
            ps.setInt(11, h.getHallCount() == null ? 1 : h.getHallCount());
            ps.setBigDecimal(12, h.getArea() == null ? BigDecimal.ZERO : h.getArea());
            ps.setInt(13, h.getFloor() == null ? 1 : h.getFloor());
            ps.setInt(14, h.getTotalFloor() == null ? 1 : h.getTotalFloor());
            ps.setString(15, h.getOrientation());
            ps.setString(16, h.getDecoration());
            ps.setInt(17, h.getMonthlyRent());
            ps.setString(18, h.getDepositRule());
            ps.setInt(19, h.getServiceFee() == null ? 0 : h.getServiceFee());
            ps.setString(20, h.getMetroLine());
            ps.setString(21, h.getMetroStation());
            ps.setInt(22, h.getMetroDistance() == null ? 0 : h.getMetroDistance());
            ps.setString(23, h.getTags());
            ps.setString(24, h.getCoverImg());
            ps.setString(25, h.getGallery());
            ps.setString(26, h.getIntro());
            ps.setString(27, h.getHighlights());
            ps.setBigDecimal(28, h.getLat() == null ? BigDecimal.ZERO : h.getLat());
            ps.setBigDecimal(29, h.getLng() == null ? BigDecimal.ZERO : h.getLng());
            ps.setInt(30, h.getElevator() == null ? 1 : h.getElevator());
            ps.setInt(31, h.getStatus() == null ? 1 : h.getStatus());
            ps.setInt(32, h.getFeatured() == null ? 0 : h.getFeatured());
            ps.setString(33, h.getPublishTime() == null ? java.time.LocalDate.now().toString() : h.getPublishTime().toString());
            ps.setString(34, h.getAvailableDate() == null ? java.time.LocalDate.now().toString() : h.getAvailableDate().toString());
            ps.setString(35, h.getCityCode() == null || h.getCityCode().isBlank() ? "dalian" : h.getCityCode());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    private void setNullableLong(PreparedStatement ps, int index, Long value) throws java.sql.SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    public void update(Long id, House h) {
        jdbc.update("UPDATE house SET type_id=?,community_id=?,agent_id=?,title=?,subtitle=?,district=?,street=?,"
                        + "address=?,layout=?,room_count=?,hall_count=?,area=?,floor=?,total_floor=?,orientation=?,"
                        + "decoration=?,monthly_rent=?,deposit_rule=?,service_fee=?,metro_line=?,metro_station=?,"
                        + "metro_distance=?,tags=?,cover_img=?,gallery=?,intro=?,highlights=?,lat=?,lng=?,elevator=?,"
                        + "status=?,featured=?,city_code=?,update_time=CURRENT_TIMESTAMP WHERE id=?",
                h.getTypeId(), h.getCommunityId(), h.getAgentId(), h.getTitle(), h.getSubtitle(), h.getDistrict(),
                h.getStreet(), h.getAddress(), h.getLayout(), h.getRoomCount(), h.getHallCount(), h.getArea(),
                h.getFloor(), h.getTotalFloor(), h.getOrientation(), h.getDecoration(), h.getMonthlyRent(),
                h.getDepositRule(), h.getServiceFee(), h.getMetroLine(), h.getMetroStation(), h.getMetroDistance(),
                h.getTags(), h.getCoverImg(), h.getGallery(), h.getIntro(), h.getHighlights(), h.getLat(), h.getLng(),
                h.getElevator(), h.getStatus(), h.getFeatured(),
                h.getCityCode() == null || h.getCityCode().isBlank() ? "dalian" : h.getCityCode(), id);
    }

    // 【答辩 Q3｜数据库层面的“成功”是什么】
    // jdbc.update 执行 DELETE 会返回受影响行数：1 = 确实删掉一行，0 = 没有匹配记录。
    // 这里方法签名是 void、没往外传，所以“到底删没删到”由上层 HouseService.delete 的 findById 预检查保证。
    public void delete(Long id) {
        jdbc.update("DELETE FROM house WHERE id = ?", id);
    }

    public void updateStatus(Long id, Integer status) {
        jdbc.update("UPDATE house SET status=?, update_time=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    public void incrementView(Long id) {
        jdbc.update("UPDATE house SET view_count = COALESCE(view_count, 0) + 1 WHERE id = ?", id);
    }

    public long countOnline() {
        return countOnline(null);
    }

    public long countOnline(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE status = 1 AND city_code = ?",
                    Long.class, city);
            return value == null ? 0 : value;
        }
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE status = 1", Long.class);
        return value == null ? 0 : value;
    }

    public long countAll() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house", Long.class);
        return value == null ? 0 : value;
    }

    public int avgRent() {
        return avgRent(null);
    }

    public int avgRent(String city) {
        Double value;
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            value = jdbc.queryForObject("SELECT AVG(monthly_rent) FROM house WHERE status = 1 AND city_code = ?",
                    Double.class, city);
        } else {
            value = jdbc.queryForObject("SELECT AVG(monthly_rent) FROM house WHERE status = 1", Double.class);
        }
        return value == null ? 0 : Math.round(value.floatValue());
    }

    public List<HouseType> listTypes() {
        return jdbc.query("SELECT t.id, t.type_name, t.remark,"
                + " (SELECT COUNT(1) FROM house h WHERE h.type_id = t.id) AS house_count"
                + " FROM house_type t ORDER BY t.id ASC", TYPE_MAPPER);
    }

    public HouseType findType(Long id) {
        List<HouseType> list = jdbc.query("SELECT id, type_name, remark FROM house_type WHERE id = ?", TYPE_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insertType(HouseType type) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO house_type (type_name, remark) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, type.getTypeName());
            ps.setString(2, type.getRemark());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public void updateType(Long id, HouseType type) {
        jdbc.update("UPDATE house_type SET type_name=?, remark=? WHERE id=?", type.getTypeName(), type.getRemark(), id);
    }

    public void deleteType(Long id) {
        jdbc.update("DELETE FROM house_type WHERE id=?", id);
    }

    public long countByType(Long typeId) {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE type_id = ?", Long.class, typeId);
        return value == null ? 0 : value;
    }

    public List<Poi> listPois() {
        return jdbc.query("SELECT * FROM poi ORDER BY id ASC", POI_MAPPER);
    }

    public Poi findPoiByName(String name) {
        List<Poi> list = jdbc.query("SELECT * FROM poi WHERE name LIKE ? LIMIT 1", POI_MAPPER, "%" + name + "%");
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Map<String, Object>> districtDistribution() {
        return districtDistribution(null);
    }

    public List<Map<String, Object>> districtDistribution(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.queryForList("SELECT district AS name, COUNT(1) AS count, ROUND(AVG(monthly_rent)) AS avgRent"
                    + " FROM house WHERE status = 1 AND city_code = ? GROUP BY district ORDER BY count DESC", city);
        }
        return jdbc.queryForList("SELECT district AS name, COUNT(1) AS count, ROUND(AVG(monthly_rent)) AS avgRent"
                + " FROM house WHERE status = 1 GROUP BY district ORDER BY count DESC");
    }

    public List<Map<String, Object>> layoutDistribution() {
        return layoutDistribution(null);
    }

    public List<Map<String, Object>> layoutDistribution(String city) {
        if (city != null && !city.isBlank() && !"all".equals(city)) {
            return jdbc.queryForList("SELECT layout AS name, COUNT(1) AS count FROM house WHERE status = 1"
                    + " AND city_code = ? GROUP BY layout ORDER BY count DESC LIMIT 6", city);
        }
        return jdbc.queryForList("SELECT layout AS name, COUNT(1) AS count FROM house WHERE status = 1"
                + " GROUP BY layout ORDER BY count DESC LIMIT 6");
    }

    public Map<String, Object> filterOptions() {
        return filterOptions(null);
    }

    public Map<String, Object> filterOptions(String city) {
        String suffix = city != null && !city.isBlank() && !"all".equals(city)
                ? " AND city_code = '" + city.replace("'", "") + "'" : "";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orientations", jdbc.queryForList(
                "SELECT orientation FROM house WHERE status = 1 AND orientation IS NOT NULL" + suffix
                        + " GROUP BY orientation ORDER BY COUNT(1) DESC", String.class));
        result.put("decorations", jdbc.queryForList(
                "SELECT decoration FROM house WHERE status = 1 AND decoration IS NOT NULL" + suffix
                        + " GROUP BY decoration ORDER BY COUNT(1) DESC", String.class));
        List<String> tags = new ArrayList<>();
        for (String raw : jdbc.queryForList("SELECT tags FROM house WHERE status = 1 AND tags IS NOT NULL" + suffix,
                String.class)) {
            for (String tag : raw.split(",")) {
                String trimmed = tag.trim();
                if (!trimmed.isEmpty() && !tags.contains(trimmed)) {
                    tags.add(trimmed);
                }
            }
        }
        result.put("tags", tags.size() > 10 ? tags.subList(0, 10) : tags);
        Map<String, Object> rent = new LinkedHashMap<>();
        rent.put("min", jdbc.queryForObject("SELECT COALESCE(MIN(monthly_rent), 0) FROM house WHERE status = 1"
                + suffix, Integer.class));
        rent.put("max", jdbc.queryForObject("SELECT COALESCE(MAX(monthly_rent), 0) FROM house WHERE status = 1"
                + suffix, Integer.class));
        result.put("rent", rent);
        return result;
    }
}
