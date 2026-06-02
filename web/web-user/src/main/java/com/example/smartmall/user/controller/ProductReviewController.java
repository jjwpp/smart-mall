package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.ProductReview;
import com.example.smartmall.user.service.ProductReviewService;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 - 评价控制器
 */
@RestController
@RequestMapping("/user/reviews")
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    public ProductReviewController(ProductReviewService productReviewService) {
        this.productReviewService = productReviewService;
    }

    /** 分页查询商品评价 */
    @GetMapping
    public ApiResponse<Page<ProductReview>> list(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductReview::getProductId, productId)
               .orderByDesc(ProductReview::getCreatedAt);
        return ApiResponse.ok(productReviewService.page(new Page<>(page, size), wrapper));
    }

    /** 发表评价 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody ProductReview review) {
        productReviewService.save(review);
        return ApiResponse.ok();
    }

    /** 删除自己的评价 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productReviewService.removeById(id);
        return ApiResponse.ok();
    }
}
