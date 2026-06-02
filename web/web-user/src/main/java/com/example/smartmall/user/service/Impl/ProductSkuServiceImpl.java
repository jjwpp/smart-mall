package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.user.mapper.ProductSkuMapper;
import com.example.smartmall.user.service.ProductSkuService;
import com.example.smartmall.model.entity.ProductSku;
import org.springframework.stereotype.Service;

@Service
public class ProductSkuServiceImpl extends ServiceImpl<ProductSkuMapper, ProductSku> implements ProductSkuService {
}
