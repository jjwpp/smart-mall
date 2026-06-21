package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.UserFavorite;
import com.example.smartmall.user.service.ProductService;
import com.example.smartmall.user.service.UserFavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "用户-收藏")
@RestController
@RequestMapping("/user/favorites")
public class FavoriteController {

    @Resource
    private UserFavoriteService favoriteService;

    @Resource
    private ProductService productService;

    @Operation(summary = "收藏/取消收藏（toggle）")
    @PostMapping("/toggle/{productId}")
    public Result<Map<String, Object>> toggle(@PathVariable Long productId, @RequestParam Long userId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId).eq(UserFavorite::getProductId, productId);
        UserFavorite exist = favoriteService.getOne(wrapper);

        Map<String, Object> result = new HashMap<>();
        if (exist != null) {
            favoriteService.removeById(exist.getId());
            result.put("favorited", false);
        } else {
            UserFavorite fav = new UserFavorite();
            fav.setUserId(userId);
            fav.setProductId(productId);
            favoriteService.save(fav);
            result.put("favorited", true);
        }
        return Result.ok(result);
    }

    @Operation(summary = "检查是否已收藏")
    @GetMapping("/check/{productId}")
    public Result<Map<String, Object>> check(@PathVariable Long productId, @RequestParam Long userId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId).eq(UserFavorite::getProductId, productId);
        Map<String, Object> result = new HashMap<>();
        result.put("favorited", favoriteService.count(wrapper) > 0);
        return Result.ok(result);
    }

    @Operation(summary = "我的收藏列表（返回商品信息）")
    @GetMapping
    public Result<List<Product>> myFavorites(@RequestParam Long userId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId).orderByDesc(UserFavorite::getCreatedAt);
        List<UserFavorite> favs = favoriteService.list(wrapper);

        if (favs.isEmpty()) return Result.ok(Collections.emptyList());

        List<Long> productIds = favs.stream().map(UserFavorite::getProductId).collect(Collectors.toList());
        List<Product> products = productService.listByIds(productIds);

        // 按收藏时间排序
        Map<Long, Product> map = products.stream().collect(Collectors.toMap(Product::getId, p -> p));
        List<Product> sorted = new ArrayList<>();
        for (UserFavorite f : favs) {
            Product p = map.get(f.getProductId());
            if (p != null) sorted.add(p);
        }
        return Result.ok(sorted);
    }
}
