package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.service.ProductSkuService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.ProductSku;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 - 商品SKU管理控制器
 */
@Tag(name = "商品SKU管理")
@RestController
@RequestMapping("/admin/products/{productId}/skus")
public class ProductSkuController {

    @Resource
    private ProductSkuService productSkuService;

    @Operation(summary = "查询商品下全部SKU列表")
    @GetMapping
    public Result<List<ProductSku>> listByProductId(@PathVariable Long productId) {
        LambdaQueryWrapper<ProductSku> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductSku::getProductId, productId);
        return Result.ok(productSkuService.list(wrapper));
    }

    @Operation(summary = "查询SKU详情")
    @GetMapping("/{id}")
    public Result<ProductSku> getById(@PathVariable Long productId, @PathVariable Long id) {
        return Result.ok(productSkuService.getById(id));
    }

    @Operation(summary = "新增SKU")
    @PostMapping
    public Result<Void> save(@PathVariable Long productId, @RequestBody ProductSku sku) {
        sku.setProductId(productId);
        productSkuService.save(sku);
        return Result.ok();
    }

    @Operation(summary = "更新SKU")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long productId, @PathVariable Long id, @RequestBody ProductSku sku) {
        sku.setId(id);
        sku.setProductId(productId);
        productSkuService.updateById(sku);
        return Result.ok();
    }

    @Operation(summary = "删除SKU")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long productId, @PathVariable Long id) {
        productSkuService.removeById(id);
        return Result.ok();
    }
}
