package com.example.smartmall.user.service;

import com.example.smartmall.model.entity.Product;

import java.util.List;

/**
 * 商品推荐服务接口
 */
public interface RecommendService {

    /**
     * 为用户推荐商品
     *
     * @param userId 用户ID
     * @param limit  返回数量（默认10）
     * @return 推荐商品列表
     */
    List<Product> recommend(Long userId, int limit);
}
