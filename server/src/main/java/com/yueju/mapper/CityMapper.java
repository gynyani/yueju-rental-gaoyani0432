/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 城市 Mapper：MyBatis-Plus BaseMapper + 注解 SQL 聚合，供全国城市切换与城市详情使用
 */
package com.yueju.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yueju.model.City;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CityMapper extends BaseMapper<City> {

    String CARD_SQL = "SELECT c.*, "
            + "(SELECT COUNT(1) FROM house h WHERE h.city_code = c.code AND h.status = 1) AS house_count, "
            + "(SELECT COUNT(1) FROM community cm WHERE cm.city_code = c.code AND cm.status = 1) AS community_count, "
            + "(SELECT COUNT(1) FROM agent a WHERE a.city_code = c.code AND a.status = 1) AS agent_count, "
            + "(SELECT COALESCE(ROUND(AVG(h2.monthly_rent), 0), 0) FROM house h2 WHERE h2.city_code = c.code AND h2.status = 1) AS rent_avg, "
            + "(SELECT COALESCE(MIN(h3.monthly_rent), 0) FROM house h3 WHERE h3.city_code = c.code AND h3.status = 1) AS min_rent "
            + "FROM city c WHERE c.status = 1 ";

    @Select(CARD_SQL + "ORDER BY c.hot DESC, c.id ASC")
    List<City> selectCards();

    @Select(CARD_SQL + "AND c.code = #{code}")
    City selectCardByCode(String code);

    @Select("SELECT * FROM city WHERE status = 1 ORDER BY hot DESC, id ASC")
    List<City> selectBaseList();
}
