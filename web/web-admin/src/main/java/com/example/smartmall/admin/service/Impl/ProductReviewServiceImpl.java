package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.ProductReviewMapper;
import com.example.smartmall.admin.service.ProductReviewService;
import com.example.smartmall.model.entity.ProductReview;
import org.springframework.stereotype.Service;

@Service
public class ProductReviewServiceImpl extends ServiceImpl<ProductReviewMapper, ProductReview> implements ProductReviewService {
}
