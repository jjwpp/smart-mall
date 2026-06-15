package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.CouponInfoService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.CouponInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 优惠券管理控制器
 */
@Tag(name = "优惠券管理")
@RestController
@RequestMapping("/admin/coupons")
public class CouponManageController {

    @Resource
    private CouponInfoService couponInfoService;

    @Operation(summary = "分页查询优惠券列表")
    @GetMapping
    public Result<Page<CouponInfo>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name) {
        LambdaQueryWrapper<CouponInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), CouponInfo::getCouponName, name)
                .orderByDesc(CouponInfo::getCreateTime);
        return Result.ok(couponInfoService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询优惠券详情")
    @GetMapping("/{id}")
    public Result<CouponInfo> getById(@PathVariable Long id) {
        return Result.ok(couponInfoService.getById(id));
    }

    @Operation(summary = "新建优惠券")
    @PostMapping
    public Result<Void> save(@RequestBody CouponInfo coupon) {
        couponInfoService.save(coupon);
        return Result.ok();
    }

    @Operation(summary = "编辑优惠券")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody CouponInfo coupon) {
        coupon.setId(id);
        couponInfoService.updateById(coupon);
        return Result.ok();
    }

    @Operation(summary = "删除优惠券")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        couponInfoService.removeById(id);
        return Result.ok();
    }
}
