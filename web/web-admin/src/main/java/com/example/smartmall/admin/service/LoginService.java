package com.example.smartmall.admin.service;

import com.example.smartmall.admin.vo.login.CaptchaVo;
import com.example.smartmall.admin.vo.login.EmailLoginVo;
import com.example.smartmall.admin.vo.login.LoginVo;
import com.example.smartmall.model.dto.LoginResponse;

public interface LoginService {

    CaptchaVo getCaptcha();

    String login(LoginVo loginVo);

    /**
     * 发送邮箱验证码
     * @param email 邮箱地址
     */
    void sendEmailCode(String email);

    /**
     * 邮箱验证码登录（用户不存在则自动注册）
     * @param vo 邮箱 + 验证码
     * @return JWT Token
     */
    LoginResponse emailLogin(EmailLoginVo vo);
}
