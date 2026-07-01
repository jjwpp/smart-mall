package com.example.smartmall.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AI 智能助手服务
 */
@SpringBootApplication(scanBasePackages = {
        "com.example.smartmall.ai",
        "com.example.smartmall.common"
})
@MapperScan("com.example.smartmall.ai.mapper")
public class AiApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
