package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.SysUser;
import com.example.smartmall.admin.service.SysUserService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 用户管理控制器
 */
@RestController
@RequestMapping("/admin/users")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /** 分页查询用户列表 */
    @GetMapping
    public ApiResponse<Page<SysUser>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(SysUser::getUsername, keyword)
                   .or().like(SysUser::getNickname, keyword)
                   .or().like(SysUser::getPhone, keyword);
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);
        return ApiResponse.ok(sysUserService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询用户 */
    @GetMapping("/{id}")
    public ApiResponse<SysUser> getById(@PathVariable Long id) {
        return ApiResponse.ok(sysUserService.getById(id));
    }

    /** 新增用户 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody SysUser user) {
        sysUserService.save(user);
        return ApiResponse.ok();
    }

    /** 更新用户 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody SysUser user) {
        user.setId(id);
        sysUserService.updateById(user);
        return ApiResponse.ok();
    }

    /** 删除用户 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysUserService.removeById(id);
        return ApiResponse.ok();
    }

    /** 启用/禁用用户 */
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        sysUserService.updateById(user);
        return ApiResponse.ok();
    }
}
