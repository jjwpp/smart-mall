package com.example.smartmall.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.MallOrder;
import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface MallOrderMapper extends BaseMapper<MallOrder> {

    /** 月度销售额统计 */
    List<Map<String, Object>> selectMonthlySales();

    /** 近7天每日订单量 */
    List<Map<String, Object>> selectLast7DaysOrders();

    /** 订单状态分布统计 */
    List<Map<String, Object>> selectStatusDistribution();

    /** 今日销售额 */
    BigDecimal selectTodaySales();
}
