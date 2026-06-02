package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.SysRole;
import com.example.smartmall.admin.service.SysRoleService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 角色管理控制器
 */
@RestController
@RequestMapping("/admin/roles")
public class SysRoleController {

    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    /** 分页查询角色列表 */
    @GetMapping
    public ApiResponse<Page<SysRole>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(SysRole::getCreatedAt);
        return ApiResponse.ok(sysRoleService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询角色 */
    @GetMapping("/{id}")
    public ApiResponse<SysRole> getById(@PathVariable Long id) {
        return ApiResponse.ok(sysRoleService.getById(id));
    }

    /** 新增角色 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody SysRole role) {
        sysRoleService.save(role);
        return ApiResponse.ok();
    }

    /** 更新角色 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody SysRole role) {
        role.setId(id);
        sysRoleService.updateById(role);
        return ApiResponse.ok();
    }

    /** 删除角色 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysRoleService.removeById(id);
        return ApiResponse.ok();
    }
}
