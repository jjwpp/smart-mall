package com.example.smartmall.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * DeepSeek AI 配置属性
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekConfig {

    /** DeepSeek API Key */
    private String apiKey;

    /** DeepSeek API 地址 */
    private String baseUrl = "https://api.deepseek.com";

    /** 默认模型 */
    private String model = "deepseek-chat";

    /** 最大 Token */
    private Integer maxTokens = 4096;

    /** 温度参数 */
    private Double temperature = 0.7;
}
