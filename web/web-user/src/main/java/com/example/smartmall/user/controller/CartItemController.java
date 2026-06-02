package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.CartItem;
import com.example.smartmall.user.service.CartItemService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 购物车控制器
 */
@RestController
@RequestMapping("/user/cart")
public class CartItemController {

    private final CartItemService cartItemService;

    public CartItemController(CartItemService cartItemService) {
        this.cartItemService = cartItemService;
    }

    /** 查询用户购物车列表 */
    @GetMapping
    public ApiResponse<List<CartItem>> list(@RequestParam Long userId) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId)
               .orderByDesc(CartItem::getUpdatedAt);
        return ApiResponse.ok(cartItemService.list(wrapper));
    }

    /** 添加商品到购物车 */
    @PostMapping
    public ApiResponse<Void> add(@RequestBody CartItem item) {
        // 检查是否已存在相同SKU，存在则累加数量
        if (item.getSkuId() != null) {
            LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(CartItem::getUserId, item.getUserId())
                   .eq(CartItem::getSkuId, item.getSkuId());
            CartItem existing = cartItemService.getOne(wrapper);
            if (existing != null) {
                existing.setQuantity(existing.getQuantity() + item.getQuantity());
                cartItemService.updateById(existing);
                return ApiResponse.ok();
            }
        }
        cartItemService.save(item);
        return ApiResponse.ok();
    }

    /** 更新购物车项数量 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestParam Integer quantity) {
        CartItem item = new CartItem();
        item.setId(id);
        item.setQuantity(quantity);
        cartItemService.updateById(item);
        return ApiResponse.ok();
    }

    /** 选中/取消选中 */
    @PatchMapping("/{id}/selected")
    public ApiResponse<Void> toggleSelected(@PathVariable Long id, @RequestParam Integer selected) {
        CartItem item = new CartItem();
        item.setId(id);
        item.setSelected(selected);
        cartItemService.updateById(item);
        return ApiResponse.ok();
    }

    /** 删除购物车项 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        cartItemService.removeById(id);
        return ApiResponse.ok();
    }

    /** 清空购物车 */
    @DeleteMapping
    public ApiResponse<Void> clear(@RequestParam Long userId) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId);
        cartItemService.remove(wrapper);
        return ApiResponse.ok();
    }
}
