package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.service.ProductCategoryService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.ProductCategory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 - 商品分类管理控制器
 */
@Tag(name = "商品分类管理")
@RestController
@RequestMapping("/admin/categories")
public class ProductCategoryController {

    @Resource
    private ProductCategoryService productCategoryService;

    @Operation(summary = "查询全部分类列表")
    @GetMapping
    public Result<List<ProductCategory>> list() {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(ProductCategory::getSortOrder);
        return Result.ok(productCategoryService.list(wrapper));
    }

    @Operation(summary = "查询分类详情")
    @GetMapping("/{id}")
    public Result<ProductCategory> getById(@PathVariable Long id) {
        return Result.ok(productCategoryService.getById(id));
    }

    @Operation(summary = "新增分类")
    @PostMapping
    public Result<Void> save(@RequestBody ProductCategory category) {
        productCategoryService.save(category);
        return Result.ok();
    }

    @Operation(summary = "更新分类")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ProductCategory category) {
        category.setId(id);
        productCategoryService.updateById(category);
        return Result.ok();
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productCategoryService.removeById(id);
        return Result.ok();
    }
}
