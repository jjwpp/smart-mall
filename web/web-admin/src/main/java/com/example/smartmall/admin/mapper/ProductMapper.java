package com.example.smartmall.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.smartmall.model.entity.Product;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /** 热销商品 Top 5 */
    List<Map<String, Object>> selectHotProducts();
}
