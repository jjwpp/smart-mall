package com.example.smartmall.user.service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.user.mapper.ProductReviewMapper;
import com.example.smartmall.user.service.ProductReviewService;
import com.example.smartmall.model.entity.ProductReview;
import org.springframework.stereotype.Service;

@Service
public class ProductReviewServiceImpl extends ServiceImpl<ProductReviewMapper, ProductReview> implements ProductReviewService {
}
