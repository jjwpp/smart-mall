package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.ProductReviewService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.ProductReview;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 评价管理控制器
 */
@Tag(name = "评价管理")
@RestController
@RequestMapping("/admin/reviews")
public class ProductReviewController {

    @Resource
    private ProductReviewService productReviewService;

    @Operation(summary = "分页查询评价列表")
    @GetMapping
    public Result<Page<ProductReview>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Integer rating) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(productId != null, ProductReview::getProductId, productId)
                .eq(rating != null, ProductReview::getRating, rating)
                .orderByDesc(ProductReview::getCreatedAt);
        return Result.ok(productReviewService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询评价详情")
    @GetMapping("/{id}")
    public Result<ProductReview> getById(@PathVariable Long id) {
        return Result.ok(productReviewService.getById(id));
    }

    @Operation(summary = "删除评价")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productReviewService.removeById(id);
        return Result.ok();
    }
}
