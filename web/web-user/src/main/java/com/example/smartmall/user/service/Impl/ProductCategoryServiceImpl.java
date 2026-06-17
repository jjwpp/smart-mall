package com.example.smartmall.user.service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.user.mapper.ProductCategoryMapper;
import com.example.smartmall.user.service.ProductCategoryService;
import com.example.smartmall.model.entity.ProductCategory;
import org.springframework.stereotype.Service;

@Service
public class ProductCategoryServiceImpl extends ServiceImpl<ProductCategoryMapper, ProductCategory> implements ProductCategoryService {
}
