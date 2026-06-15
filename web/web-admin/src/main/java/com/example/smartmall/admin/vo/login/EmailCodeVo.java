package com.example.smartmall.admin.vo.login;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发送邮箱验证码请求
 */
@Data
@Schema(description = "发送邮箱验证码")
public class EmailCodeVo {

    @Schema(description = "邮箱地址", example = "1502770757@qq.com")
    private String email;
}
