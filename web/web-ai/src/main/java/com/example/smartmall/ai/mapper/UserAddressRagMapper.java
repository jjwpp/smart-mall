package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.UserAddress;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 收货地址查询 Mapper
 */
@Mapper
public interface UserAddressRagMapper extends BaseMapper<UserAddress> {
}
