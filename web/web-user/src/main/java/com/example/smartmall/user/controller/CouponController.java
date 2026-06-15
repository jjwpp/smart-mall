package com.example.smartmall.user.controller;

import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.CouponInfo;
import com.example.smartmall.model.entity.UserCoupon;
import com.example.smartmall.user.service.UserCouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * 用户 - 优惠券控制器
 */
@Tag(name = "用户-优惠券")
@RestController
@RequestMapping("/user")
public class CouponController {

    @Resource
    private UserCouponService userCouponService;

    @Operation(summary = "查询可领取的优惠券列表")
    @GetMapping("/coupons")
    public Result<List<CouponInfo>> listAvailable(@RequestParam Long userId) {
        return Result.ok(userCouponService.listAvailable(userId));
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/coupons/{couponId}/receive")
    public Result<Void> receive(@RequestParam Long userId, @PathVariable Long couponId) {
        userCouponService.receive(userId, couponId);
        return Result.ok();
    }

    @Operation(summary = "查询我的优惠券")
    @GetMapping("/my-coupons")
    public Result<List<UserCoupon>> listMyCoupons(@RequestParam Long userId) {
        return Result.ok(userCouponService.listMyCoupons(userId));
    }

    @Operation(summary = "查询订单可用的优惠券（按金额筛选）")
    @GetMapping("/coupons/usable")
    public Result<List<UserCoupon>> listUsable(@RequestParam Long userId,
                                                @RequestParam BigDecimal totalAmount) {
        return Result.ok(userCouponService.listUsable(userId, totalAmount));
    }
}
