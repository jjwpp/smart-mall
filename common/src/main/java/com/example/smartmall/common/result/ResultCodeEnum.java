package com.example.smartmall.common.result;

import lombok.Getter;

/**
 * 统一返回结果状态信息类
 */
@Getter
public enum ResultCodeEnum {

    SUCCESS(200, "成功"),
    FAIL(201, "失败"),
    PARAM_ERROR(202, "参数不正确"),
    SERVICE_ERROR(203, "服务异常"),
    DATA_ERROR(204, "数据异常"),
    ILLEGAL_REQUEST(205, "非法请求"),
    REPEAT_SUBMIT(206, "重复提交"),
    DELETE_ERROR(207, "请先删除子集"),

    ADMIN_ACCOUNT_EXIST_ERROR(301, "账号已存在"),
    ADMIN_CAPTCHA_CODE_ERROR(302, "验证码错误"),
    ADMIN_CAPTCHA_CODE_EXPIRED(303, "验证码已过期"),
    ADMIN_CAPTCHA_CODE_NOT_FOUND(304, "未输入验证码"),


    ADMIN_LOGIN_AUTH(305, "未登陆"),
    ADMIN_ACCOUNT_NOT_EXIST_ERROR(306, "账号不存在"),
    ADMIN_ACCOUNT_ERROR(307, "用户名或密码错误"),
    ADMIN_ACCOUNT_DISABLED_ERROR(308, "该用户已被禁用"),
    ADMIN_ACCESS_FORBIDDEN(309, "无访问权限"),
    ADMIN_APARTMENT_HAS_ROOM(310, "该公寓有房间，请先删除房间"),

    APP_LOGIN_AUTH(501, "未登陆"),
    APP_LOGIN_PHONE_EMPTY(502, "手机号码为空"),
    APP_LOGIN_CODE_EMPTY(503, "验证码为空"),
    APP_SEND_SMS_TOO_OFTEN(504, "验证法发送过于频繁"),
    APP_LOGIN_CODE_EXPIRED(505, "验证码已过期"),
    APP_LOGIN_CODE_ERROR(506, "验证码错误"),
    APP_ACCOUNT_DISABLED_ERROR(507, "该用户已被禁用"),


    TOKEN_EXPIRED(601, "token过期"),
    TOKEN_INVALID(602, "token非法"),

    AFTER_SALE_NOT_FOUND(701, "售后单不存在"),
    AFTER_SALE_STATUS_ERROR(702, "售后状态不允许此操作"),
    AFTER_SALE_ORDER_NOT_PAID(703, "订单未支付，无法申请售后"),
    AFTER_SALE_ALREADY_EXISTS(704, "该订单已有进行中的售后申请"),

    // ==================== 邮箱验证码 ====================
    EMAIL_FORMAT_ERROR(801, "邮箱格式不正确"),
    EMAIL_CODE_SEND_FAILED(802, "验证码发送失败，请稍后重试"),
    EMAIL_CODE_SEND_TOO_OFTEN(803, "验证码发送过于频繁，请60秒后重试"),
    EMAIL_CODE_ERROR(804, "验证码错误"),
    EMAIL_CODE_EXPIRED(805, "验证码已过期，请重新获取"),
    EMAIL_AUTO_REGISTER_FAILED(806, "自动注册失败，请联系管理员"),

    // ==================== 支付宝支付 ====================
    PAYMENT_ORDER_NOT_FOUND(901, "订单不存在"),
    PAYMENT_ORDER_STATUS_ERROR(902, "订单状态不允许支付"),
    PAYMENT_CREATE_ERROR(903, "创建支付失败"),
    PAYMENT_SIGN_ERROR(904, "支付宝回调签名验证失败");


    private final Integer code;

    private final String message;

    ResultCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
