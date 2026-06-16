package com.example.smartmall.ai;

import com.example.smartmall.ai.config.DeepSeekConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * AI 智能助手服务
 */
@SpringBootApplication(scanBasePackages = {
        "com.example.smartmall.ai",
        "com.example.smartmall.common"
})
@MapperScan("com.example.smartmall.ai.mapper")
@EnableConfigurationProperties(DeepSeekConfig.class)
public class AiApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
