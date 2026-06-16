package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.CouponInfo;
import org.apache.ibatis.annotations.Mapper;

/**
 * RAG 优惠券只读查询
 */
@Mapper
public interface CouponRagMapper extends BaseMapper<CouponInfo> {
}
