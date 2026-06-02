package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.ProductReview;
import com.example.smartmall.admin.service.ProductReviewService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 评价管理控制器
 */
@RestController
@RequestMapping("/admin/reviews")
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    public ProductReviewController(ProductReviewService productReviewService) {
        this.productReviewService = productReviewService;
    }

    /** 分页查询评价列表 */
    @GetMapping
    public ApiResponse<Page<ProductReview>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long productId) {
        LambdaQueryWrapper<ProductReview> wrapper = new LambdaQueryWrapper<>();
        if (productId != null) {
            wrapper.eq(ProductReview::getProductId, productId);
        }
        wrapper.orderByDesc(ProductReview::getCreatedAt);
        return ApiResponse.ok(productReviewService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询评价 */
    @GetMapping("/{id}")
    public ApiResponse<ProductReview> getById(@PathVariable Long id) {
        return ApiResponse.ok(productReviewService.getById(id));
    }

    /** 删除评价 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productReviewService.removeById(id);
        return ApiResponse.ok();
    }
}
