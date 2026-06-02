package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.UserAddress;
import com.example.smartmall.user.service.UserAddressService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 收货地址控制器
 */
@RestController
@RequestMapping("/user/addresses")
public class UserAddressController {

    private final UserAddressService userAddressService;

    public UserAddressController(UserAddressService userAddressService) {
        this.userAddressService = userAddressService;
    }

    /** 查询当前用户的地址列表 */
    @GetMapping
    public ApiResponse<List<UserAddress>> list(@RequestParam Long userId) {
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId)
               .orderByDesc(UserAddress::getIsDefault)
               .orderByDesc(UserAddress::getUpdatedAt);
        return ApiResponse.ok(userAddressService.list(wrapper));
    }

    /** 根据ID查询地址 */
    @GetMapping("/{id}")
    public ApiResponse<UserAddress> getById(@PathVariable Long id) {
        return ApiResponse.ok(userAddressService.getById(id));
    }

    /** 新增地址 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody UserAddress address) {
        userAddressService.save(address);
        return ApiResponse.ok();
    }

    /** 更新地址 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody UserAddress address) {
        address.setId(id);
        userAddressService.updateById(address);
        return ApiResponse.ok();
    }

    /** 删除地址 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        userAddressService.removeById(id);
        return ApiResponse.ok();
    }

    /** 设为默认地址 */
    @PatchMapping("/{id}/default")
    public ApiResponse<Void> setDefault(@PathVariable Long id, @RequestParam Long userId) {
        // 先将该用户所有地址取消默认
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId);
        UserAddress update = new UserAddress();
        update.setIsDefault(0);
        userAddressService.update(update, wrapper);
        // 再将目标地址设为默认
        UserAddress target = new UserAddress();
        target.setId(id);
        target.setIsDefault(1);
        userAddressService.updateById(target);
        return ApiResponse.ok();
    }
}
