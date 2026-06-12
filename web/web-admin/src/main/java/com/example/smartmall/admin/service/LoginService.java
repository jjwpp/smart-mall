package com.example.smartmall.admin.service;

import com.example.smartmall.admin.vo.login.CaptchaVo;
import com.example.smartmall.admin.vo.login.LoginVo;

public interface LoginService {

    CaptchaVo getCaptcha();

    String login(LoginVo loginVo);
}
