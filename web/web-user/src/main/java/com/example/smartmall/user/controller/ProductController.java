package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductCategory;
import com.example.smartmall.model.entity.ProductSku;
import com.example.smartmall.user.service.ProductCategoryService;
import com.example.smartmall.user.service.ProductService;
import com.example.smartmall.user.service.ProductSkuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 商品浏览控制器
 */
@Tag(name = "用户-商品浏览")
@RestController
@RequestMapping("/user/products")
public class ProductController {

    @Resource
    private ProductService productService;

    @Resource
    private ProductSkuService productSkuService;

    @Resource
    private ProductCategoryService productCategoryService;

    @Operation(summary = "分页搜索商品列表")
    @GetMapping
    public Result<Page<Product>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(keyword), Product::getName, keyword)
                .eq(categoryId != null, Product::getCategoryId, categoryId)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreatedAt);
        return Result.ok(productService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询热销商品 Top 8")
    @GetMapping("/hot")
    public Result<List<Product>> hotProducts() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("LIMIT 8");
        return Result.ok(productService.list(wrapper));
    }

    @Operation(summary = "查询商品详情")
    @GetMapping("/{id}")
    public Result<Product> getById(@PathVariable Long id) {
        return Result.ok(productService.getById(id));
    }

    @Operation(summary = "查询商品SKU列表")
    @GetMapping("/{id}/skus")
    public Result<List<ProductSku>> listSkus(@PathVariable Long id) {
        LambdaQueryWrapper<ProductSku> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductSku::getProductId, id)
                .eq(ProductSku::getStatus, 1);
        return Result.ok(productSkuService.list(wrapper));
    }

    @Operation(summary = "查询商品分类列表")
    @GetMapping("/categories")
    public Result<List<ProductCategory>> listCategories() {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCategory::getStatus, 1)
                .orderByAsc(ProductCategory::getSortOrder);
        return Result.ok(productCategoryService.list(wrapper));
    }
}
