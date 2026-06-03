package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.UserAddress;
import com.example.smartmall.user.service.UserAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 收货地址控制器
 */
@Tag(name = "用户-收货地址")
@RestController
@RequestMapping("/user/addresses")
public class UserAddressController {

    @Resource
    private UserAddressService userAddressService;

    @Operation(summary = "查询我的收货地址列表")
    @GetMapping
    public Result<List<UserAddress>> list(@RequestParam Long userId) {
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId)
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getCreatedAt);
        return Result.ok(userAddressService.list(wrapper));
    }

    @Operation(summary = "查询地址详情")
    @GetMapping("/{id}")
    public Result<UserAddress> getById(@PathVariable Long id) {
        return Result.ok(userAddressService.getById(id));
    }

    @Operation(summary = "新增收货地址")
    @PostMapping
    public Result<Void> save(@RequestBody UserAddress address) {
        userAddressService.save(address);
        return Result.ok();
    }

    @Operation(summary = "更新收货地址")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody UserAddress address) {
        address.setId(id);
        userAddressService.updateById(address);
        return Result.ok();
    }

    @Operation(summary = "设为默认地址")
    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id, @RequestParam Long userId) {
        // 先将其他地址取消默认
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId);
        List<UserAddress> addresses = userAddressService.list(wrapper);
        for (UserAddress addr : addresses) {
            if (addr.getIsDefault() != null && addr.getIsDefault() == 1) {
                addr.setIsDefault(0);
                userAddressService.updateById(addr);
            }
        }
        // 设置当前地址为默认
        UserAddress address = new UserAddress();
        address.setId(id);
        address.setIsDefault(1);
        userAddressService.updateById(address);
        return Result.ok();
    }

    @Operation(summary = "删除收货地址")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userAddressService.removeById(id);
        return Result.ok();
    }
}
