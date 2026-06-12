package com.example.smartmall.admin.controller;

import com.example.smartmall.admin.service.AuthService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.dto.LoginResponse;
import com.example.smartmall.model.dto.RegisterRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器 — 注册、Token 校验
 */
@Tag(name = "认证管理")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @Operation(summary = "服务健康检查")
    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("Auth Service OK");
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @Operation(summary = "校验 Token 并返回当前用户信息")
    @GetMapping("/me")
    public Result<LoginResponse.UserInfo> me(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.fail(401, "未提供有效的 Authorization 请求头");
        }
        String token = authHeader.substring(7);
        LoginResponse.UserInfo userInfo = authService.validateAndGetUser(token);
        return Result.ok(userInfo);
    }

    @Operation(summary = "刷新 Token（校验通过后返回新 Token）")
    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.fail(401, "未提供有效的 Authorization 请求头");
        }
        String token = authHeader.substring(7);
        LoginResponse.UserInfo userInfo = authService.validateAndGetUser(token);
        LoginResponse response = new LoginResponse(token, System.currentTimeMillis() + 2 * 60 * 60 * 1000L, userInfo);
        return Result.ok(response);
    }
}
