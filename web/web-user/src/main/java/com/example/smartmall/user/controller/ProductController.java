package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.user.service.ProductService;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 - 商品浏览控制器
 */
@RestController
@RequestMapping("/user/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /** 分页查询上架商品 */
    @GetMapping
    public ApiResponse<Page<Product>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, 1); // 只查上架商品
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Product::getName, keyword);
        }
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Product::getSales)
               .orderByDesc(Product::getCreatedAt);
        return ApiResponse.ok(productService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询商品详情 */
    @GetMapping("/{id}")
    public ApiResponse<Product> getById(@PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null || product.getStatus() != 1) {
            return ApiResponse.ok(null);
        }
        return ApiResponse.ok(product);
    }
}
