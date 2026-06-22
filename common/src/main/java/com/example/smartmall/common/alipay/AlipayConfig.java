package com.example.smartmall.common.alipay;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 支付宝客户端配置
 * 自动处理密钥格式：如果 key 不带 PEM 头，自动添加并分行
 */
@Configuration
@EnableConfigurationProperties(AlipayProperties.class)
public class AlipayConfig {

    private static final Logger log = LoggerFactory.getLogger(AlipayConfig.class);

    private static final String RSA_PRIVATE_KEY_HEADER = "-----BEGIN PRIVATE KEY-----";
    private static final String RSA_PRIVATE_KEY_FOOTER = "-----END PRIVATE KEY-----";
    private static final String RSA_PUBLIC_KEY_HEADER = "-----BEGIN PUBLIC KEY-----";
    private static final String RSA_PUBLIC_KEY_FOOTER = "-----END PUBLIC KEY-----";

    @Bean
    public AlipayClient alipayClient(AlipayProperties props) {
        // 直接使用原始密钥（SDK 内部会自行添加 PEM 头）
        String privateKey = props.getPrivateKey();
        String alipayPublicKey = props.getAlipayPublicKey();

        log.info("Alipay client init: gateway={} appId={} keyLen={}",
                props.getGatewayUrl(), props.getAppId(), privateKey != null ? privateKey.length() : 0);

        return new DefaultAlipayClient(
                props.getGatewayUrl(),
                props.getAppId(),
                privateKey,
                "json",
                "UTF-8",
                alipayPublicKey,
                "RSA2"
        );
    }

    /**
     * 格式化应用私钥为 PEM 格式
     */
    static String formatPrivateKey(String key) {
        if (key == null || key.isEmpty()) return "";
        String trimmed = key.replaceAll("\\s+", "");
        if (trimmed.contains("BEGIN") && trimmed.contains("PRIVATE KEY")) {
            // 已经包含 PEM 头，直接返回（保持原格式）
            return key;
        }
        // 纯 Base64 → 添加 PEM 头，每 64 字符换行
        return wrapPem(RSA_PRIVATE_KEY_HEADER, trimmed, RSA_PRIVATE_KEY_FOOTER);
    }

    /**
     * 格式化支付宝公钥为 PEM 格式
     */
    static String formatPublicKey(String key) {
        if (key == null || key.isEmpty()) return "";
        String trimmed = key.replaceAll("\\s+", "");
        if (trimmed.contains("BEGIN") && trimmed.contains("PUBLIC KEY")) {
            return key;
        }
        return wrapPem(RSA_PUBLIC_KEY_HEADER, trimmed, RSA_PUBLIC_KEY_FOOTER);
    }

    private static String wrapPem(String header, String body, String footer) {
        StringBuilder sb = new StringBuilder();
        sb.append(header).append("\n");
        for (int i = 0; i < body.length(); i += 64) {
            int end = Math.min(i + 64, body.length());
            sb.append(body, i, end).append("\n");
        }
        sb.append("\n").append(footer).append("\n");
        return sb.toString();
    }
}
