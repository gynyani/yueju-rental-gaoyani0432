/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源数据访问：动态筛选、分页、相似房源、AI 候选池
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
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

    public HouseRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    public PageResult<House> page(String keyword, String district, Integer roomCount,
                                  Integer minRent, Integer maxRent, String metro, String tag,
                                  Long typeId, Integer status, String sort,
                                  long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        appendFilters(where, params, keyword, district, roomCount, minRent, maxRent, metro, tag, typeId, status);

        long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM house h" + where, params, Long.class);
        int limit = (int) Math.min(pageSize, 100);
        int offset = (int) Math.max(0, (pageNum - 1) * pageSize);
        params.put("limit", limit);
        params.put("offset", offset);

        String order = orderBy(sort);
        String sql = "SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + where + order + " LIMIT :limit OFFSET :offset";
        List<House> list = namedJdbc.query(sql, params, HOUSE_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    private void appendFilters(StringBuilder where, Map<String, Object> params, String keyword, String district,
                               Integer roomCount, Integer minRent, Integer maxRent, String metro, String tag,
                               Long typeId, Integer status) {
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (h.title LIKE :kw OR h.district LIKE :kw OR h.street LIKE :kw")
                    .append(" OR h.tags LIKE :kw OR h.metro_station LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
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
        if (status != null) {
            where.append(" AND h.status = :status ");
            params.put("status", status);
        }
    }

    private String orderBy(String sort) {
        if (sort == null) {
            return " ORDER BY h.featured DESC, h.publish_time DESC, h.id ASC ";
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
                return " ORDER BY h.publish_time DESC, h.id ASC ";
            case "popular":
                return " ORDER BY h.featured DESC, h.id ASC ";
            default:
                return " ORDER BY h.featured DESC, h.publish_time DESC, h.id ASC ";
        }
    }

    public House findById(Long id) {
        List<House> list = jdbc.query(
                "SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id WHERE h.id = ?",
                HOUSE_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<House> findFeatured(int limit) {
        return jdbc.query("SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " WHERE h.status = 1 AND h.featured = 1 ORDER BY h.publish_time DESC LIMIT ?",
                HOUSE_MAPPER, limit);
    }

    public List<House> findSimilar(Long id, String district, int monthlyRent, int limit) {
        return jdbc.query("SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
                + " WHERE h.status = 1 AND h.id <> ? AND (h.district = ? OR ABS(h.monthly_rent - ?) <= 600)"
                + " ORDER BY ABS(h.monthly_rent - ?) ASC, h.featured DESC LIMIT ?",
                HOUSE_MAPPER, id, district, monthlyRent, monthlyRent, limit);
    }

    public House findNeighbor(Long id, boolean next) {
        String sql = next
                ? "SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id WHERE h.status = 1 AND h.id > ? ORDER BY h.id ASC LIMIT 1"
                : "SELECT h.*, t.type_name FROM house h LEFT JOIN house_type t ON h.type_id = t.id WHERE h.status = 1 AND h.id < ? ORDER BY h.id DESC LIMIT 1";
        List<House> list = jdbc.query(sql, HOUSE_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<House> findForAdvisor(List<String> districts, int minRent, int maxRent,
                                     Integer minRooms, int limit) {
        StringBuilder sql = new StringBuilder("SELECT h.*, t.type_name FROM house h"
                + " LEFT JOIN house_type t ON h.type_id = t.id WHERE h.status = 1"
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
        StringBuilder sql = new StringBuilder("SELECT h.*, t.type_name FROM house h"
                + " LEFT JOIN house_type t ON h.type_id = t.id WHERE h.id IN (");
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
        String sql = "INSERT INTO house (type_id,title,subtitle,district,street,address,layout,room_count,hall_count,"
                + "area,floor,total_floor,orientation,decoration,monthly_rent,deposit_rule,service_fee,metro_line,"
                + "metro_station,metro_distance,tags,cover_img,gallery,intro,highlights,lat,lng,status,featured,publish_time)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, h.getTypeId() == null ? 1L : h.getTypeId());
            ps.setString(2, h.getTitle());
            ps.setString(3, h.getSubtitle());
            ps.setString(4, h.getDistrict());
            ps.setString(5, h.getStreet());
            ps.setString(6, h.getAddress());
            ps.setString(7, h.getLayout());
            ps.setInt(8, h.getRoomCount() == null ? 1 : h.getRoomCount());
            ps.setInt(9, h.getHallCount() == null ? 1 : h.getHallCount());
            ps.setBigDecimal(10, h.getArea() == null ? BigDecimal.ZERO : h.getArea());
            ps.setInt(11, h.getFloor() == null ? 1 : h.getFloor());
            ps.setInt(12, h.getTotalFloor() == null ? 1 : h.getTotalFloor());
            ps.setString(13, h.getOrientation());
            ps.setString(14, h.getDecoration());
            ps.setInt(15, h.getMonthlyRent());
            ps.setString(16, h.getDepositRule());
            ps.setInt(17, h.getServiceFee() == null ? 0 : h.getServiceFee());
            ps.setString(18, h.getMetroLine());
            ps.setString(19, h.getMetroStation());
            ps.setInt(20, h.getMetroDistance() == null ? 0 : h.getMetroDistance());
            ps.setString(21, h.getTags());
            ps.setString(22, h.getCoverImg());
            ps.setString(23, h.getGallery());
            ps.setString(24, h.getIntro());
            ps.setString(25, h.getHighlights());
            ps.setBigDecimal(26, h.getLat() == null ? BigDecimal.ZERO : h.getLat());
            ps.setBigDecimal(27, h.getLng() == null ? BigDecimal.ZERO : h.getLng());
            ps.setInt(28, h.getStatus() == null ? 1 : h.getStatus());
            ps.setInt(29, h.getFeatured() == null ? 0 : h.getFeatured());
            ps.setString(30, h.getPublishTime() == null ? java.time.LocalDate.now().toString() : h.getPublishTime().toString());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public void update(Long id, House h) {
        jdbc.update("UPDATE house SET type_id=?,title=?,subtitle=?,district=?,street=?,address=?,layout=?,"
                        + "room_count=?,hall_count=?,area=?,floor=?,total_floor=?,orientation=?,decoration=?,"
                        + "monthly_rent=?,deposit_rule=?,service_fee=?,metro_line=?,metro_station=?,metro_distance=?,"
                        + "tags=?,cover_img=?,gallery=?,intro=?,highlights=?,lat=?,lng=?,status=?,featured=?,"
                        + "update_time=CURRENT_TIMESTAMP WHERE id=?",
                h.getTypeId(), h.getTitle(), h.getSubtitle(), h.getDistrict(), h.getStreet(), h.getAddress(),
                h.getLayout(), h.getRoomCount(), h.getHallCount(), h.getArea(), h.getFloor(), h.getTotalFloor(),
                h.getOrientation(), h.getDecoration(), h.getMonthlyRent(), h.getDepositRule(), h.getServiceFee(),
                h.getMetroLine(), h.getMetroStation(), h.getMetroDistance(), h.getTags(), h.getCoverImg(),
                h.getGallery(), h.getIntro(), h.getHighlights(), h.getLat(), h.getLng(), h.getStatus(),
                h.getFeatured(), id);
    }

    public void delete(Long id) {
        jdbc.update("DELETE FROM house WHERE id = ?", id);
    }

    public void updateStatus(Long id, Integer status) {
        jdbc.update("UPDATE house SET status=?, update_time=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    public long countOnline() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house WHERE status = 1", Long.class);
        return value == null ? 0 : value;
    }

    public long countAll() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house", Long.class);
        return value == null ? 0 : value;
    }

    public int avgRent() {
        Double value = jdbc.queryForObject("SELECT AVG(monthly_rent) FROM house WHERE status = 1", Double.class);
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
        return jdbc.queryForList("SELECT district AS name, COUNT(1) AS count, ROUND(AVG(monthly_rent)) AS avgRent"
                + " FROM house WHERE status = 1 GROUP BY district ORDER BY count DESC");
    }

    public List<Map<String, Object>> layoutDistribution() {
        return jdbc.queryForList("SELECT layout AS name, COUNT(1) AS count FROM house WHERE status = 1"
                + " GROUP BY layout ORDER BY count DESC LIMIT 6");
    }
}
