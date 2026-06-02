package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.ProductSku;
import com.example.smartmall.admin.service.ProductSkuService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 - 商品SKU管理控制器
 */
@RestController
@RequestMapping("/admin/products/{productId}/skus")
public class ProductSkuController {

    private final ProductSkuService productSkuService;

    public ProductSkuController(ProductSkuService productSkuService) {
        this.productSkuService = productSkuService;
    }

    /** 查询某商品的SKU列表 */
    @GetMapping
    public ApiResponse<List<ProductSku>> list(@PathVariable Long productId) {
        LambdaQueryWrapper<ProductSku> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductSku::getProductId, productId)
               .orderByAsc(ProductSku::getId);
        return ApiResponse.ok(productSkuService.list(wrapper));
    }

    /** 根据ID查询SKU */
    @GetMapping("/{id}")
    public ApiResponse<ProductSku> getById(@PathVariable Long id) {
        return ApiResponse.ok(productSkuService.getById(id));
    }

    /** 新增SKU */
    @PostMapping
    public ApiResponse<Void> create(@PathVariable Long productId, @RequestBody ProductSku sku) {
        sku.setProductId(productId);
        productSkuService.save(sku);
        return ApiResponse.ok();
    }

    /** 更新SKU */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody ProductSku sku) {
        sku.setId(id);
        productSkuService.updateById(sku);
        return ApiResponse.ok();
    }

    /** 删除SKU */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productSkuService.removeById(id);
        return ApiResponse.ok();
    }

    /** 启用/禁用SKU */
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        ProductSku sku = new ProductSku();
        sku.setId(id);
        sku.setStatus(status);
        productSkuService.updateById(sku);
        return ApiResponse.ok();
    }
}
