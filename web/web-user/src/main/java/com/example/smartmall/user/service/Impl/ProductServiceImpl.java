package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.user.mapper.ProductMapper;
import com.example.smartmall.user.service.ProductService;
import com.example.smartmall.model.entity.Product;
import org.springframework.stereotype.Service;

@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {
}
