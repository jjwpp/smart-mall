package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.PaymentRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 支付操作 Mapper
 */
@Mapper
public interface PaymentRagMapper extends BaseMapper<PaymentRecord> {
}
