package com.example.smartmall.common.constant;

public class RedisConstant {
    // 管理员登录验证码缓存前缀
    public static final String ADMIN_LOGIN_PREFIX = "admin:login:";
    // 管理员登录验证码缓存有效期
    public static final Integer ADMIN_LOGIN_CAPTCHA_TTL_SEC = 60;
    // APP登录验证码缓存前缀
    public static final String APP_LOGIN_PREFIX = "app:login:";
    // APP登录验证码缓存有效期
    public static final Integer APP_LOGIN_CODE_TIME_SEC = 60;
    public static final Integer APP_LOGIN_CODE_TTL_SEC = 60 * 10;
}
