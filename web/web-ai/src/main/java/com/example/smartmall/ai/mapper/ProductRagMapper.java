package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * RAG 商品知识库只读查询
 */
@Mapper
public interface ProductRagMapper extends BaseMapper<Product> {
}
