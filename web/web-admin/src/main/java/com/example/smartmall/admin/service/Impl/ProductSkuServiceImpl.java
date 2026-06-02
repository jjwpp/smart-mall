package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.ProductSkuMapper;
import com.example.smartmall.admin.service.ProductSkuService;
import com.example.smartmall.model.entity.ProductSku;
import org.springframework.stereotype.Service;

@Service
public class ProductSkuServiceImpl extends ServiceImpl<ProductSkuMapper, ProductSku> implements ProductSkuService {
}
