package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.FileService;
import com.example.smartmall.admin.service.ProductService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 管理员 - 商品管理控制器
 */
@Tag(name = "商品管理")
@RestController
@RequestMapping("/admin/products")
public class ProductController {

    @Resource
    private ProductService productService;

    @Autowired
    private FileService fileService;

    @Operation(summary = "分页查询商品列表")
    @GetMapping
    public Result<Page<Product>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), Product::getName, name)
                .eq(categoryId != null, Product::getCategoryId, categoryId)
                .eq(status != null, Product::getStatus, status)
                .orderByDesc(Product::getCreatedAt);
        return Result.ok(productService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询商品详情")
    @GetMapping("/{id}")
    public Result<Product> getById(@PathVariable Long id) {
        return Result.ok(productService.getById(id));
    }

    @Operation(summary = "新增商品（支持上传封面图）")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> save(@RequestPart Product product,
                             @RequestPart(required = false) MultipartFile file) throws Exception {
        if (file != null && !file.isEmpty()) {
            String url = fileService.upload(file);
            product.setCoverUrl(url);
        }
        productService.save(product);
        return Result.ok();
    }

    @Operation(summary = "更新商品（支持上传封面图）")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> update(@PathVariable Long id,
                               @RequestPart Product product,
                               @RequestPart(required = false) MultipartFile file) throws Exception {
        if (file != null && !file.isEmpty()) {
            String url = fileService.upload(file);
            product.setCoverUrl(url);
        }
        product.setId(id);
        productService.updateById(product);
        return Result.ok();
    }

    @Operation(summary = "商品上架/下架")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        Product product = new Product();
        product.setId(id);
        product.setStatus(status);
        productService.updateById(product);
        return Result.ok();
    }

    @Operation(summary = "删除商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.removeById(id);
        return Result.ok();
    }
}
