package com.example.smartmall.admin.vo.login;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 邮箱验证码登录请求
 */
@Data
@Schema(description = "邮箱验证码登录")
public class EmailLoginVo {

    @Schema(description = "邮箱地址", example = "1502770757@qq.com")
    private String email;

    @Schema(description = "6位验证码", example = "123456")
    private String code;
}
