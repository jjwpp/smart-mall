package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.ProductCategory;
import com.example.smartmall.admin.service.ProductCategoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 - 商品分类管理控制器
 */
@RestController
@RequestMapping("/admin/categories")
public class ProductCategoryController {

    private final ProductCategoryService productCategoryService;

    public ProductCategoryController(ProductCategoryService productCategoryService) {
        this.productCategoryService = productCategoryService;
    }

    /** 树形分类列表 */
    @GetMapping
    public ApiResponse<List<ProductCategory>> tree() {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(ProductCategory::getSortOrder);
        return ApiResponse.ok(productCategoryService.list(wrapper));
    }

    /** 根据ID查询分类 */
    @GetMapping("/{id}")
    public ApiResponse<ProductCategory> getById(@PathVariable Long id) {
        return ApiResponse.ok(productCategoryService.getById(id));
    }

    /** 新增分类 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody ProductCategory category) {
        productCategoryService.save(category);
        return ApiResponse.ok();
    }

    /** 更新分类 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody ProductCategory category) {
        category.setId(id);
        productCategoryService.updateById(category);
        return ApiResponse.ok();
    }

    /** 删除分类 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productCategoryService.removeById(id);
        return ApiResponse.ok();
    }

    /** 启用/禁用分类 */
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        ProductCategory category = new ProductCategory();
        category.setId(id);
        category.setStatus(status);
        productCategoryService.updateById(category);
        return ApiResponse.ok();
    }
}
