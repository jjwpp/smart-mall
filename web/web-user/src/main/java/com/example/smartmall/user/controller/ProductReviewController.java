package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.ProductReview;
import com.example.smartmall.user.service.ProductReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 - 评价控制器
 */
@Tag(name = "用户-评价")
@RestController
@RequestMapping("/user/reviews")
public class ProductReviewController {

    @Resource
    private ProductReviewService productReviewService;

    @Operation(summary = "分页查询商品评价")
    @GetMapping("/product/{productId}")
    public Result<Page<ProductReview>> listByProduct(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductReview::getProductId, productId)
                .orderByDesc(ProductReview::getCreatedAt);
        return Result.ok(productReviewService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询我的评价")
    @GetMapping("/mine")
    public Result<?> myReviews(@RequestParam Long userId) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductReview::getUserId, userId)
                .orderByDesc(ProductReview::getCreatedAt);
        return Result.ok(productReviewService.list(wrapper));
    }

    @Operation(summary = "发表评价")
    @PostMapping
    public Result<Void> create(@RequestBody ProductReview review) {
        productReviewService.save(review);
        return Result.ok();
    }

    @Operation(summary = "删除我的评价")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, @RequestParam Long userId) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductReview::getId, id)
                .eq(ProductReview::getUserId, userId);
        productReviewService.remove(wrapper);
        return Result.ok();
    }
}
