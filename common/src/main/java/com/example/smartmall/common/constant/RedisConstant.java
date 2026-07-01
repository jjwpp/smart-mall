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

    // ==================== 邮箱验证码 ====================
    // 邮箱验证码缓存前缀
    public static final String EMAIL_CODE_PREFIX = "email:code:";
    // 邮箱发送冷却标记前缀
    public static final String EMAIL_COOLDOWN_PREFIX = "email:cooldown:";
    // 验证码有效期（秒）
    public static final Integer EMAIL_CODE_TTL_SEC = 300;  // 5分钟
    // 发送冷却时间（秒）
    public static final Integer EMAIL_COOLDOWN_SEC = 60;   // 60秒

    // ==================== 推荐系统 ====================
    /** 用户类目偏好得分 Sorted Set 前缀 */
    public static final String USER_CATEGORY_SCORE_KEY = "user:%d:category_score";
    /** 推荐结果缓存前缀 */
    public static final String RECOMMEND_CACHE_KEY = "recommend:user:%d";
    /** 推荐结果缓存有效期（分钟） */
    public static final long RECOMMEND_CACHE_TTL_MINUTES = 10;
    /** 推荐偏好类目取 Top N */
    public static final int RECOMMEND_TOP_CATEGORIES = 3;
}
