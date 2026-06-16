package com.example.smartmall.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.ProductCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * RAG 分类只读查询
 */
@Mapper
public interface CategoryRagMapper extends BaseMapper<ProductCategory> {
}
