package com.example.smartmall.ai.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j API 文档配置
 */
@Configuration
public class Knife4jConfiguration {

    @Bean
    public OpenAPI aiOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Smart Mall - AI 智能助手接口")
                        .version("1.0")
                        .description("AI 聊天、商品问答、推荐、客服 统一接口"));
    }
}
