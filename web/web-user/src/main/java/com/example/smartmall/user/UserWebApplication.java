package com.example.smartmall.user;

import com.example.smartmall.common.alipay.AlipayConfig;
import com.example.smartmall.common.alipay.AlipayProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

/**
 * 用户端 Web 服务 — 商品浏览、购物车、订单、支付、评价、地址
 * 端口：8202（商品）+ 8203（交易）合并为单服务
 */
@SpringBootApplication(scanBasePackages = {
        "com.example.smartmall.user",
        "com.example.smartmall.common"
})
@EnableConfigurationProperties(AlipayProperties.class)
@Import(AlipayConfig.class)
public class UserWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserWebApplication.class, args);
    }
}
