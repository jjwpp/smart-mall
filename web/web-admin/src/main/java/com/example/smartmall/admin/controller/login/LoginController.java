package com.example.smartmall.admin.controller.login;

import com.example.smartmall.admin.service.LoginService;
import com.example.smartmall.admin.vo.login.CaptchaVo;
import com.example.smartmall.admin.vo.login.EmailCodeVo;
import com.example.smartmall.admin.vo.login.EmailLoginVo;
import com.example.smartmall.admin.vo.login.LoginVo;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.dto.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台管理系统登录管理")
@RestController
@RequestMapping("/admin")
public class LoginController {

    @Autowired
    private LoginService service;

    @Operation(summary = "获取图形验证码")
    @GetMapping("login/captcha")
    public Result<CaptchaVo> getCaptcha() {
        CaptchaVo result = service.getCaptcha();
        return Result.ok(result);
    }

    @Operation(summary = "用户名密码登录")
    @PostMapping("login")
    public Result<String> login(@RequestBody LoginVo loginVo) {
        String jwt = service.login(loginVo);
        return Result.ok(jwt);
    }

    @Operation(summary = "获取登陆用户个人信息")
    @GetMapping("info")
    public Result<Void> info() {
        return Result.ok();
    }

    // ==================== 邮箱验证码登录 ====================

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("login/sendEmailCode")
    public Result<Void> sendEmailCode(@RequestBody EmailCodeVo vo) {
        service.sendEmailCode(vo.getEmail());
        return Result.ok();
    }

    @Operation(summary = "邮箱验证码登录（含自动注册）")
    @PostMapping("login/emailLogin")
    public Result<LoginResponse> emailLogin(@RequestBody EmailLoginVo vo) {
        LoginResponse response = service.emailLogin(vo);
        return Result.ok(response);
    }
}
