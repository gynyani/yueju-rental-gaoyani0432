/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 业务数据访问：订单、预约、收藏、评价、需求
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
import com.yueju.model.Favorite;
import com.yueju.model.HouseComment;
import com.yueju.model.RentOrder;
import com.yueju.model.RentalDemand;
import com.yueju.model.Viewing;
import com.yueju.util.JdbcKeyUtil;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class BusinessRepository {

    private static final RowMapper<RentOrder> ORDER_MAPPER = new BeanPropertyRowMapper<>(RentOrder.class);
    private static final RowMapper<Viewing> VIEWING_MAPPER = new BeanPropertyRowMapper<>(Viewing.class);
    private static final RowMapper<HouseComment> COMMENT_MAPPER = new BeanPropertyRowMapper<>(HouseComment.class);
    private static final RowMapper<Favorite> FAVORITE_MAPPER = new BeanPropertyRowMapper<>(Favorite.class);
    private static final RowMapper<RentalDemand> DEMAND_MAPPER = new BeanPropertyRowMapper<>(RentalDemand.class);

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public BusinessRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    // ==================== 订单 ====================
    public PageResult<RentOrder> pageOrders(String keyword, Integer status, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (o.order_no LIKE :kw OR h.title LIKE :kw OR u.nickname LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (status != null) {
            where.append(" AND o.status = :status ");
            params.put("status", status);
        }
        String base = " FROM rent_order o LEFT JOIN house h ON o.house_id=h.id LEFT JOIN tenant_user u ON o.user_id=u.id" + where;
        Long total = namedJdbc.queryForObject("SELECT COUNT(1)" + base, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<RentOrder> list = namedJdbc.query("SELECT o.*, h.title AS house_title, h.cover_img, u.nickname AS user_name"
                + base + " ORDER BY o.id DESC LIMIT :limit OFFSET :offset", params, ORDER_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public List<RentOrder> myOrders(Long userId) {
        return jdbc.query("SELECT o.*, h.title AS house_title, h.cover_img FROM rent_order o"
                + " LEFT JOIN house h ON o.house_id=h.id WHERE o.user_id=? ORDER BY o.id DESC", ORDER_MAPPER, userId);
    }

    public RentOrder findOrder(Long id) {
        List<RentOrder> list = jdbc.query("SELECT o.*, h.title AS house_title, h.cover_img, u.nickname AS user_name"
                + " FROM rent_order o LEFT JOIN house h ON o.house_id=h.id LEFT JOIN tenant_user u ON o.user_id=u.id"
                + " WHERE o.id=?", ORDER_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean existsOrderNo(String orderNo) {
        Long count = jdbc.queryForObject("SELECT COUNT(1) FROM rent_order WHERE order_no=?", Long.class, orderNo);
        return count != null && count > 0;
    }

    public Long insertOrder(RentOrder order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO rent_order (order_no,user_id,house_id,start_date,months,monthly_rent,deposit_amount,"
                            + "total_amount,status,remark) VALUES (?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, order.getOrderNo());
            ps.setLong(2, order.getUserId());
            ps.setLong(3, order.getHouseId());
            ps.setString(4, order.getStartDate() == null ? java.time.LocalDate.now().toString() : order.getStartDate().toString());
            ps.setInt(5, order.getMonths());
            ps.setInt(6, order.getMonthlyRent());
            ps.setInt(7, order.getDepositAmount());
            ps.setInt(8, order.getTotalAmount());
            ps.setInt(9, order.getStatus() == null ? 1 : order.getStatus());
            ps.setString(10, order.getRemark());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public void updateOrderStatus(Long id, Integer status) {
        jdbc.update("UPDATE rent_order SET status=?, update_time=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    public void deleteOrder(Long id) {
        jdbc.update("DELETE FROM rent_order WHERE id=?", id);
    }

    public long countOrders() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM rent_order", Long.class);
        return value == null ? 0 : value;
    }

    public long sumSignedAmount() {
        Long value = jdbc.queryForObject("SELECT COALESCE(SUM(total_amount),0) FROM rent_order WHERE status IN (3,4)", Long.class);
        return value == null ? 0 : value;
    }

    // ==================== 预约看房 ====================
    public Long insertViewing(Viewing viewing) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO viewing_appointment (user_id,house_id,name,phone,visit_date,time_slot,status,remark)"
                            + " VALUES (?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, viewing.getUserId());
            ps.setLong(2, viewing.getHouseId());
            ps.setString(3, viewing.getName());
            ps.setString(4, viewing.getPhone());
            ps.setString(5, viewing.getVisitDate().toString());
            ps.setString(6, viewing.getTimeSlot());
            ps.setInt(7, viewing.getStatus() == null ? 1 : viewing.getStatus());
            ps.setString(8, viewing.getRemark());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public List<Viewing> myViewings(Long userId) {
        return jdbc.query("SELECT v.*, h.title AS house_title, h.cover_img FROM viewing_appointment v"
                + " LEFT JOIN house h ON v.house_id=h.id WHERE v.user_id=? ORDER BY v.id DESC", VIEWING_MAPPER, userId);
    }

    public PageResult<Viewing> pageViewings(String keyword, Integer status, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (v.name LIKE :kw OR v.phone LIKE :kw OR h.title LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (status != null) {
            where.append(" AND v.status = :status ");
            params.put("status", status);
        }
        String base = " FROM viewing_appointment v LEFT JOIN house h ON v.house_id=h.id" + where;
        Long total = namedJdbc.queryForObject("SELECT COUNT(1)" + base, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<Viewing> list = namedJdbc.query("SELECT v.*, h.title AS house_title, h.cover_img" + base
                + " ORDER BY v.id DESC LIMIT :limit OFFSET :offset", params, VIEWING_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public Viewing findViewing(Long id) {
        List<Viewing> list = jdbc.query("SELECT v.*, h.title AS house_title FROM viewing_appointment v"
                + " LEFT JOIN house h ON v.house_id=h.id WHERE v.id=?", VIEWING_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public void updateViewingStatus(Long id, Integer status) {
        jdbc.update("UPDATE viewing_appointment SET status=? WHERE id=?", status, id);
    }

    public long countPendingViewings() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM viewing_appointment WHERE status IN (1,2)", Long.class);
        return value == null ? 0 : value;
    }

    // ==================== 评价 ====================
    public List<HouseComment> commentsByHouse(Long houseId) {
        return jdbc.query("SELECT c.*, u.nickname FROM house_comment c LEFT JOIN tenant_user u ON c.user_id=u.id"
                + " WHERE c.house_id=? AND c.is_show=1 ORDER BY c.id DESC", COMMENT_MAPPER, houseId);
    }

    public List<HouseComment> allVisibleComments(int limit) {
        return jdbc.query("SELECT c.*, u.nickname, h.title AS house_title FROM house_comment c"
                + " LEFT JOIN tenant_user u ON c.user_id=u.id LEFT JOIN house h ON c.house_id=h.id"
                + " WHERE c.is_show=1 ORDER BY c.id DESC LIMIT ?", COMMENT_MAPPER, limit);
    }

    public List<HouseComment> commentsByUser(Long userId) {
        return jdbc.query("SELECT c.*, h.title AS house_title FROM house_comment c"
                + " LEFT JOIN house h ON c.house_id=h.id WHERE c.user_id=? AND c.is_show=1 ORDER BY c.id DESC",
                COMMENT_MAPPER, userId);
    }

    public PageResult<HouseComment> pageComments(String keyword, Integer isShow, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (c.content LIKE :kw OR h.title LIKE :kw OR u.nickname LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (isShow != null) {
            where.append(" AND c.is_show = :isShow ");
            params.put("isShow", isShow);
        }
        String base = " FROM house_comment c LEFT JOIN house h ON c.house_id=h.id LEFT JOIN tenant_user u ON c.user_id=u.id" + where;
        Long total = namedJdbc.queryForObject("SELECT COUNT(1)" + base, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<HouseComment> list = namedJdbc.query("SELECT c.*, u.nickname, h.title AS house_title" + base
                + " ORDER BY c.id DESC LIMIT :limit OFFSET :offset", params, COMMENT_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public Long insertComment(HouseComment comment) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO house_comment (user_id,house_id,content,score,is_show) VALUES (?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, comment.getUserId());
            ps.setLong(2, comment.getHouseId());
            ps.setString(3, comment.getContent());
            ps.setInt(4, comment.getScore() == null ? 5 : comment.getScore());
            ps.setInt(5, 1);
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public void updateCommentShow(Long id, Integer isShow) {
        jdbc.update("UPDATE house_comment SET is_show=? WHERE id=?", isShow, id);
    }

    public void deleteComment(Long id) {
        jdbc.update("DELETE FROM house_comment WHERE id=?", id);
    }

    public long countComments() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM house_comment", Long.class);
        return value == null ? 0 : value;
    }

    public double avgCommentScore(Long houseId) {
        Double value = jdbc.queryForObject("SELECT AVG(score) FROM house_comment WHERE house_id=? AND is_show=1",
                Double.class, houseId);
        return value == null ? 0 : Math.round(value * 10) / 10.0;
    }

    // ==================== 收藏 ====================
    public List<Favorite> favoritesByUser(Long userId) {
        return jdbc.query("SELECT * FROM favorite WHERE user_id=? ORDER BY id DESC", FAVORITE_MAPPER, userId);
    }

    public boolean existsFavorite(Long userId, Long houseId) {
        Long count = jdbc.queryForObject("SELECT COUNT(1) FROM favorite WHERE user_id=? AND house_id=?",
                Long.class, userId, houseId);
        return count != null && count > 0;
    }

    public void addFavorite(Long userId, Long houseId) {
        if (!existsFavorite(userId, houseId)) {
            jdbc.update("INSERT INTO favorite (user_id, house_id) VALUES (?,?)", userId, houseId);
        }
    }

    public void removeFavorite(Long userId, Long houseId) {
        jdbc.update("DELETE FROM favorite WHERE user_id=? AND house_id=?", userId, houseId);
    }

    public long countFavorites(Long userId) {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM favorite WHERE user_id=?", Long.class, userId);
        return value == null ? 0 : value;
    }

    public long totalFavorites() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM favorite", Long.class);
        return value == null ? 0 : value;
    }

    // ==================== 租房需求 ====================
    public Long insertDemand(RentalDemand demand) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO rental_demand (user_id,demand_type,district,layout,budget_min,budget_max,move_in_date,"
                            + "contact,phone,remark,status) VALUES (?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, demand.getUserId() == null ? 0 : demand.getUserId());
            ps.setString(2, demand.getDemandType());
            ps.setString(3, demand.getDistrict());
            ps.setString(4, demand.getLayout());
            ps.setInt(5, demand.getBudgetMin() == null ? 0 : demand.getBudgetMin());
            ps.setInt(6, demand.getBudgetMax() == null ? 0 : demand.getBudgetMax());
            ps.setString(7, demand.getMoveInDate() == null ? java.time.LocalDate.now().toString() : demand.getMoveInDate().toString());
            ps.setString(8, demand.getContact());
            ps.setString(9, demand.getPhone());
            ps.setString(10, demand.getRemark());
            ps.setInt(11, 1);
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public List<RentalDemand> myDemands(Long userId) {
        return jdbc.query("SELECT * FROM rental_demand WHERE user_id=? ORDER BY id DESC", DEMAND_MAPPER, userId);
    }

    public PageResult<RentalDemand> pageDemands(String keyword, Integer status, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (district LIKE :kw OR layout LIKE :kw OR contact LIKE :kw OR remark LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (status != null) {
            where.append(" AND status = :status ");
            params.put("status", status);
        }
        Long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM rental_demand" + where, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<RentalDemand> list = namedJdbc.query("SELECT * FROM rental_demand" + where
                + " ORDER BY id DESC LIMIT :limit OFFSET :offset", params, DEMAND_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public void updateDemandStatus(Long id, Integer status) {
        jdbc.update("UPDATE rental_demand SET status=? WHERE id=?", status, id);
    }

    public void deleteDemand(Long id) {
        jdbc.update("DELETE FROM rental_demand WHERE id=?", id);
    }
}
