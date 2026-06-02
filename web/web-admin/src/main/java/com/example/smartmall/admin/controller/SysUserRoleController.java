package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.SysUserRole;
import com.example.smartmall.admin.service.SysUserRoleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员 - 用户角色关联控制器
 */
@RestController
@RequestMapping("/admin/user-roles")
public class SysUserRoleController {

    private final SysUserRoleService sysUserRoleService;

    public SysUserRoleController(SysUserRoleService sysUserRoleService) {
        this.sysUserRoleService = sysUserRoleService;
    }

    /** 查询用户的角色列表 */
    @GetMapping
    public ApiResponse<List<Long>> listByUser(@RequestParam Long userId) {
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        List<Long> roleIds = sysUserRoleService.list(wrapper).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());
        return ApiResponse.ok(roleIds);
    }

    /** 为用户分配角色 */
    @PostMapping
    public ApiResponse<Void> assign(@RequestParam Long userId, @RequestBody List<Long> roleIds) {
        // 先删除旧关联
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        sysUserRoleService.remove(wrapper);
        // 再批量插入新关联
        List<SysUserRole> userRoles = roleIds.stream().map(roleId -> {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            return ur;
        }).collect(Collectors.toList());
        sysUserRoleService.saveBatch(userRoles);
        return ApiResponse.ok();
    }

    /** 移除用户的某个角色 */
    @DeleteMapping
    public ApiResponse<Void> remove(@RequestParam Long userId, @RequestParam Long roleId) {
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId)
               .eq(SysUserRole::getRoleId, roleId);
        sysUserRoleService.remove(wrapper);
        return ApiResponse.ok();
    }
}
