package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.CartItem;
import com.example.smartmall.user.service.CartItemService;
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

    @Operation(summary = "查询购物车列表")
    @GetMapping
    public Result<List<CartItem>> list(@RequestParam Long userId) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getCreatedAt);
        return Result.ok(cartItemService.list(wrapper));
    }

    @Operation(summary = "添加商品到购物车")
    @PostMapping
    public Result<Void> add(@RequestBody CartItem cartItem) {
        cartItemService.save(cartItem);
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
}
