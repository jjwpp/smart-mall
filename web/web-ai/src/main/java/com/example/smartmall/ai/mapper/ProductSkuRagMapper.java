package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.ProductSku;
import org.apache.ibatis.annotations.Mapper;

/**
 * RAG SKU 只读查询
 */
@Mapper
public interface ProductSkuRagMapper extends BaseMapper<ProductSku> {
}
