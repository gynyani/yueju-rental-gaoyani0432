/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 轮播图 Mapper：MyBatis-Plus BaseMapper 提供通用 CRUD，定制查询走注解 SQL
 */
package com.yueju.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yueju.model.Banner;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BannerMapper extends BaseMapper<Banner> {

    /** 取启用中的轮播图：当前城市优先，其次通用城市（city_code 为空），按排序升序 */
    @Select("SELECT * FROM banner WHERE status = 1 "
            + "AND (city_code = #{city} OR city_code = '' OR city_code IS NULL) "
            + "ORDER BY sort ASC, id ASC")
    List<Banner> selectEnabled(String city);
}
