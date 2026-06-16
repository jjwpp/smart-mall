package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.MallOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 订单操作 Mapper
 */
@Mapper
public interface MallOrderRagMapper extends BaseMapper<MallOrder> {
}
