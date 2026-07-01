package com.example.smartmall.user.controller;

import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.user.service.RecommendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商品推荐控制器
 *
 * GET /user/recommend?userId=1001&limit=10
 */
@Tag(name = "用户-商品推荐")
@RestController
@RequestMapping("/user/recommend")
public class RecommendController {

    @Resource
    private RecommendService recommendService;

    @Operation(summary = "获取个性化推荐商品列表")
    @GetMapping
    public Result<List<Product>> recommend(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Product> products = recommendService.recommend(userId, limit);
        return Result.ok(products);
    }
}
