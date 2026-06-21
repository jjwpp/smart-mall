package com.example.smartmall.user.controller;

import com.example.smartmall.user.mapper.SysUserMapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.SysUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "用户-个人资料")
@RestController
@RequestMapping("/user/profile")
public class ProfileController {

    @Resource
    private SysUserMapper sysUserMapper;

    @Operation(summary = "获取用户信息")
    @GetMapping("/{userId}")
    public Result<SysUser> get(@PathVariable Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) return Result.fail(701, "用户不存在");
        user.setPassword(null); // 不返回密码
        return Result.ok(user);
    }

    @Operation(summary = "更新用户头像")
    @PutMapping("/avatar")
    public Result<Void> updateAvatar(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        String avatar = (String) body.get("avatar");
        SysUser user = new SysUser();
        user.setId(userId);
        user.setAvatar(avatar);
        sysUserMapper.updateById(user);
        return Result.ok();
    }
}
