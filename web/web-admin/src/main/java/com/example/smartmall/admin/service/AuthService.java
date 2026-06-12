package com.example.smartmall.admin.service;

import com.example.smartmall.model.dto.LoginResponse;
import com.example.smartmall.model.dto.RegisterRequest;

/**
 * 认证服务接口 — 注册、Token 校验
 */
public interface AuthService {

    /**
     * 用户注册
     * @param request 注册请求
     */
    void register(RegisterRequest request);

    /**
     * 校验 Token 并返回用户信息
     * @param token JWT Token
     * @return 用户信息（含角色）
     */
    LoginResponse.UserInfo validateAndGetUser(String token);
}
