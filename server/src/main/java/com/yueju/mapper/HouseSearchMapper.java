/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 房源动态检索 Mapper：使用 MyBatis XML 式脚本完成全国城市 + 多条件组合筛选
 */
package com.yueju.mapper;

import com.yueju.model.House;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HouseSearchMapper {

    // 【答辩 Q2｜筛选条件是怎么拼出来的】
    // 这段字符串会被下面 @Select 的 <script> 当动态 SQL 解析：每个 <if> 对应一个筛选项，参数为空就不拼进去。
    // 所有值都用 #{} 占位（PreparedStatement 参数绑定），不是字符串拼接，所以前端传 ' OR 1=1 也没用，天然防注入。
    // 为什么抽成常量：count 和 search 共用同一段条件，口径不一致会让页码和实际条数对不上。
    String FILTERS = " WHERE h.status = #{status} "//查询语句拼接
            + "<if test='city != null and city != \"\"'> AND h.city_code = #{city} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (h.title LIKE CONCAT(CONCAT('%', #{keyword}), '%') OR h.district LIKE CONCAT(CONCAT('%', #{keyword}), '%') OR h.street LIKE CONCAT(CONCAT('%', #{keyword}), '%') OR h.tags LIKE CONCAT(CONCAT('%', #{keyword}), '%') OR h.metro_station LIKE CONCAT(CONCAT('%', #{keyword}), '%')) </if>"
            + "<if test='district != null and district != \"\" and district != \"全部\"'> AND h.district = #{district} </if>"
            + "<if test='roomCount != null and roomCount > 0'> AND h.room_count = #{roomCount} </if>"
            + "<if test='minRent != null'> AND h.monthly_rent &gt;= #{minRent} </if>"
            + "<if test='maxRent != null'> AND h.monthly_rent &lt;= #{maxRent} </if>"
            + "<if test='metro != null and metro != \"\"'> AND h.metro_line LIKE CONCAT(CONCAT('%', #{metro}), '%') </if>"
            + "<if test='tag != null and tag != \"\"'> AND h.tags LIKE CONCAT(CONCAT('%', #{tag}), '%') </if>"
            + "<if test='typeId != null'> AND h.type_id = #{typeId} </if>"
            + "<if test='communityId != null'> AND h.community_id = #{communityId} </if>"
            + "<if test='orientation != null and orientation != \"\"'> AND h.orientation LIKE CONCAT(CONCAT('%', #{orientation}), '%') </if>"
            + "<if test='decoration != null and decoration != \"\"'> AND h.decoration = #{decoration} </if>"
            + "<if test='elevator != null'> AND h.elevator = #{elevator} </if>";

    @Select("<script>SELECT COUNT(1) FROM house h" + FILTERS + "</script>")
    long count(@Param("city") String city,
               @Param("keyword") String keyword,
               @Param("district") String district,
               @Param("roomCount") Integer roomCount,
               @Param("minRent") Integer minRent,
               @Param("maxRent") Integer maxRent,
               @Param("metro") String metro,
               @Param("tag") String tag,
               @Param("typeId") Long typeId,
               @Param("communityId") Long communityId,
               @Param("orientation") String orientation,
               @Param("decoration") String decoration,
               @Param("elevator") Integer elevator,
               @Param("status") Integer status);

    @Select("<script>"
            + "SELECT h.*, t.type_name, c.name AS community_name, a.name AS agent_name, ci.name AS city_name"
            + " FROM house h LEFT JOIN house_type t ON h.type_id = t.id"
            + " LEFT JOIN community c ON h.community_id = c.id"
            + " LEFT JOIN agent a ON h.agent_id = a.id"
            + " LEFT JOIN city ci ON h.city_code = ci.code"
            + FILTERS
            // 【答辩 Q2｜排序为什么不用前端传的字段名】
            // 下面是 <choose> 白名单：只有 price_asc / price_desc / area_desc / newest / popular 五种合法值，
            // 其它任何字符串都落到 <otherwise> 用默认排序。如果写成 "ORDER BY " + sort，就是一个 ORDER BY 注入口子。
            // 每个分支后面都补了 h.id ASC，是为了翻页稳定：租金相同的房源不会在两页里重复或被跳过。
            + "<choose>"
            + "<when test='sort == \"price_asc\" or sort == \"rentAsc\"'> ORDER BY h.monthly_rent ASC, h.id ASC </when>"
            + "<when test='sort == \"price_desc\" or sort == \"rentDesc\"'> ORDER BY h.monthly_rent DESC, h.id ASC </when>"
            + "<when test='sort == \"area_desc\" or sort == \"areaDesc\"'> ORDER BY h.area DESC, h.id ASC </when>"
            + "<when test='sort == \"newest\" or sort == \"latest\"'> ORDER BY h.publish_time DESC, h.id ASC </when>"
            + "<when test='sort == \"popular\"'> ORDER BY h.view_count DESC, h.id ASC </when>"
            + "<otherwise> ORDER BY h.featured DESC, h.publish_time DESC, h.id ASC </otherwise>"
            + "</choose>"
            // 【答辩 Q2｜分页就这一句】MySQL 的 LIMIT 行数 OFFSET 偏移量，两个值由 HouseRepository 算好传进来；
            // 前端一页 9 条，翻到第 3 页就是 OFFSET 18。
            + " LIMIT #{limit} OFFSET #{offset}"
            + "</script>")
    List<House> search(@Param("city") String city,
                       @Param("keyword") String keyword,
                       @Param("district") String district,
                       @Param("roomCount") Integer roomCount,
                       @Param("minRent") Integer minRent,
                       @Param("maxRent") Integer maxRent,
                       @Param("metro") String metro,
                       @Param("tag") String tag,
                       @Param("typeId") Long typeId,
                       @Param("communityId") Long communityId,
                       @Param("orientation") String orientation,
                       @Param("decoration") String decoration,
                       @Param("elevator") Integer elevator,
                       @Param("status") Integer status,
                       @Param("sort") String sort,
                       @Param("offset") int offset,
                       @Param("limit") int limit);
}


