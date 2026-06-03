package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.service.SysUserRoleService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.SysUserRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 - 用户角色关联控制器
 */
@Tag(name = "用户角色管理")
@RestController
@RequestMapping("/admin/user-roles")
public class SysUserRoleController {

    @Resource
    private SysUserRoleService sysUserRoleService;

    @Operation(summary = "查询用户已分配的角色列表")
    @GetMapping("/user/{userId}")
    public Result<List<SysUserRole>> listByUserId(@PathVariable Long userId) {
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        return Result.ok(sysUserRoleService.list(wrapper));
    }

    @Operation(summary = "分配角色给用户")
    @PostMapping
    public Result<Void> assign(@RequestBody SysUserRole userRole) {
        sysUserRoleService.save(userRole);
        return Result.ok();
    }

    @Operation(summary = "移除用户角色")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        sysUserRoleService.removeById(id);
        return Result.ok();
    }

    @Operation(summary = "批量分配角色")
    @PostMapping("/batch")
    public Result<Void> assignBatch(@RequestParam Long userId, @RequestBody List<Long> roleIds) {
        // 先移除旧角色
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        sysUserRoleService.remove(wrapper);
        // 批量添加新角色
        for (Long roleId : roleIds) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            sysUserRoleService.save(userRole);
        }
        return Result.ok();
    }
}
