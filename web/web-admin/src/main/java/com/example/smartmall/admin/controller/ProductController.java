package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.FileService;
import com.example.smartmall.admin.service.ProductService;
import com.example.smartmall.admin.service.ProductSkuService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductSku;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 管理员 - 商品管理控制器
 */
@Tag(name = "商品管理")
@RestController
@RequestMapping("/admin/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    @Resource
    private ProductService productService;

    @Resource
    private ProductSkuService productSkuService;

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

    @Operation(summary = "新增商品（JSON格式，自动创建默认SKU）")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<Void> save(@RequestBody Product product) throws Exception {
        productService.save(product);
        createDefaultSku(product);
        return Result.ok();
    }

    @Operation(summary = "新增商品（支持上传封面图，自动创建默认SKU）")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> saveWithImage(@RequestPart Product product,
                                      @RequestPart(required = false) MultipartFile file) throws Exception {
        // 1. 处理封面图上传
        if (file != null && !file.isEmpty()) {
            String url = fileService.upload(file);
            product.setCoverUrl(url);
        }
        // 2. 保存商品
        productService.save(product);
        // 3. 自动创建默认SKU
        createDefaultSku(product);
        return Result.ok();
    }

    @Operation(summary = "更新商品（JSON格式）")
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody Product product) throws Exception {
        product.setId(id);
        productService.updateById(product);
        return Result.ok();
    }

    @Operation(summary = "更新商品（支持上传封面图）")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> updateWithImage(@PathVariable Long id,
                                        @RequestPart Product product,
                                        @RequestPart(required = false) MultipartFile file) throws Exception {
        // 处理封面图：有新文件则上传替换，无新文件则保留原 URL
        if (file != null && !file.isEmpty()) {
            // 用户明确选择了新封面 → 上传失败必须报错，不静默忽略
            String url = fileService.upload(file);
            product.setCoverUrl(url);
        } else if (!StringUtils.hasText(product.getCoverUrl())) {
            // 没有新文件且 coverUrl 为空 → 保留原图
            Product existing = productService.getById(id);
            if (existing != null && StringUtils.hasText(existing.getCoverUrl())) {
                product.setCoverUrl(existing.getCoverUrl());
            }
        }
        product.setId(id);
        productService.updateById(product);
        return Result.ok();
    }

    @Operation(summary = "商品上架/下架")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @PathVariable Long id,
            @RequestParam(required = false) Integer status,
            @RequestBody(required = false) Map<String, Integer> body) {
        // 优先取查询参数，其次取请求体
        Integer finalStatus = status;
        if (finalStatus == null && body != null) {
            finalStatus = body.get("status");
        }
        if (finalStatus == null) {
            return Result.fail(400, "缺少 status 参数");
        }
        Product product = new Product();
        product.setId(id);
        product.setStatus(finalStatus);
        productService.updateById(product);
        return Result.ok();
    }

    @Operation(summary = "删除商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.removeById(id);
        return Result.ok();
    }

    /**
     * 自动为新建商品创建默认SKU，让商品即刻拥有可售规格
     */
    private void createDefaultSku(Product product) {
        try {
            ProductSku sku = new ProductSku();
            sku.setProductId(product.getId());
            sku.setSkuName(product.getName() != null ? product.getName() : "默认规格");
            sku.setPrice(product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO);
            sku.setStock(product.getStock() != null ? product.getStock() : 0);
            sku.setSpecs("{}");  // 空规格
            sku.setStatus(1);
            productSkuService.save(sku);
            log.info("已为商品 #{} 自动创建默认SKU", product.getId());
        } catch (Exception e) {
            log.warn("自动创建默认SKU失败: {}", e.getMessage());
        }
    }
}
