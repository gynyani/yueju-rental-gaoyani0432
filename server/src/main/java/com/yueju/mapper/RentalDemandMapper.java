/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 求租需求 Mapper：MyBatis-Plus BaseMapper 通用 CRUD
 */
package com.yueju.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yueju.model.RentalDemand;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RentalDemandMapper extends BaseMapper<RentalDemand> {
}
