package com.example.smartmall.common.alipay;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 支付宝沙箱支付配置
 */
@Data
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {
    /** 沙箱应用 APPID */
    private String appId;
    /** 支付宝网关地址（沙箱环境） */
    private String gatewayUrl;
    /** 应用私钥 */
    private String privateKey;
    /** 支付宝公钥 */
    private String alipayPublicKey;
    /** 异步通知地址 */
    private String notifyUrl;
    /** 同步跳转地址（前端支付成功页） */
    private String returnUrl;
}
