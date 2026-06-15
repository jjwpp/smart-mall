package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.CartItem;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductSku;
import com.example.smartmall.user.service.CartItemService;
import com.example.smartmall.user.service.ProductService;
import com.example.smartmall.user.service.ProductSkuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 购物车控制器
 */
@Tag(name = "用户-购物车")
@RestController
@RequestMapping("/user/cart")
public class CartItemController {

    @Resource
    private CartItemService cartItemService;

    @Resource
    private ProductService productService;

    @Resource
    private ProductSkuService productSkuService;

    @Operation(summary = "查询购物车列表")
    @GetMapping
    public Result<List<CartItem>> list(@RequestParam Long userId) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getCreatedAt);
        List<CartItem> items = cartItemService.list(wrapper);

        // 填充商品和SKU信息
        for (CartItem item : items) {
            enrichCartItem(item);
        }

        return Result.ok(items);
    }

    @Operation(summary = "添加商品到购物车")
    @PostMapping
    public Result<Void> add(@RequestBody CartItem cartItem) {
        // 默认值处理
        if (cartItem.getSelected() == null) {
            cartItem.setSelected(1);
        }
        // 默认数量处理
        if (cartItem.getQuantity() == null || cartItem.getQuantity() < 1) {
            cartItem.setQuantity(1);
        }

        // 查询购物车是否已存在同一用户、同一商品、同一SKU的记录
        // 注意：skuId 可能为 null（无规格商品），MyBatis-Plus 的 eq 会忽略 null 条件
        //      必须显式处理 isNull，否则无SKU商品会被重复插入
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, cartItem.getUserId())
                .eq(CartItem::getProductId, cartItem.getProductId());
        if (cartItem.getSkuId() != null) {
            wrapper.eq(CartItem::getSkuId, cartItem.getSkuId());
        } else {
            wrapper.isNull(CartItem::getSkuId);
        }
        CartItem existing = cartItemService.getOne(wrapper, false);

        if (existing != null) {
            // 已存在：累加数量
            existing.setQuantity(existing.getQuantity() + cartItem.getQuantity());
            cartItemService.updateById(existing);
        } else {
            // 不存在：新增记录
            cartItemService.save(cartItem);
        }
        return Result.ok();
    }

    @Operation(summary = "更新购物车商品数量")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody CartItem cartItem) {
        cartItem.setId(id);
        cartItemService.updateById(cartItem);
        return Result.ok();
    }

    @Operation(summary = "删除购物车商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cartItemService.removeById(id);
        return Result.ok();
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping("/clear")
    public Result<Void> clear(@RequestParam Long userId) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId);
        cartItemService.remove(wrapper);
        return Result.ok();
    }

    /**
     * 为购物车条目填充商品名称、SKU名称、价格、封面图
     */
    private void enrichCartItem(CartItem item) {
        // 获取商品信息
        if (item.getProductId() != null) {
            Product product = productService.getById(item.getProductId());
            if (product != null) {
                item.setProductName(product.getName());
                item.setCoverUrl(product.getCoverUrl());
                item.setProductPrice(product.getPrice());
            }
        }

        // 获取SKU信息（SKU价格覆盖商品默认价格，SKU图片优先）
        if (item.getSkuId() != null) {
            ProductSku sku = productSkuService.getById(item.getSkuId());
            if (sku != null) {
                item.setSkuName(sku.getSkuName());
                item.setSkuImageUrl(sku.getImageUrl());
                if (sku.getPrice() != null) {
                    item.setProductPrice(sku.getPrice());
                }
            }
        }
    }
}
