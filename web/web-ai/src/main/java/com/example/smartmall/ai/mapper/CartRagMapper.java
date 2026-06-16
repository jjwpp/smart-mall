package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 购物车操作 Mapper（直接操作 cart_item 表）
 */
@Mapper
public interface CartRagMapper extends BaseMapper<CartItem> {
}
