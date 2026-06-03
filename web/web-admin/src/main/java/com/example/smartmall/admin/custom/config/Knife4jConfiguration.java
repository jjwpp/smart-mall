        package com.example.smartmall.admin.custom.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfiguration {

    @Bean
    public OpenAPI customOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("智能商城后台管理 API")
                        .version("1.0.0")
                        .description("后台管理系统API")
                        .contact(new Contact()
                                .name("Smart Mall Team")));
    }

    @Bean
    public GroupedOpenApi loginAPI() {
        return GroupedOpenApi.builder()
                .group("1-登录认证")
                .pathsToMatch("/api/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi userAPI() {
        return GroupedOpenApi.builder()
                .group("2-用户管理")
                .pathsToMatch("/admin/users/**")
                .build();
    }

    @Bean
    public GroupedOpenApi roleAPI() {
        return GroupedOpenApi.builder()
                .group("3-角色管理")
                .pathsToMatch("/admin/roles/**")
                .build();
    }

    @Bean
    public GroupedOpenApi userRoleAPI() {
        return GroupedOpenApi.builder()
                .group("4-用户角色")
                .pathsToMatch("/admin/user-roles/**")
                .build();
    }

    @Bean
    public GroupedOpenApi productAPI() {
        return GroupedOpenApi.builder()
                .group("5-商品管理")
                .pathsToMatch("/admin/products/**")
                .build();
    }

    @Bean
    public GroupedOpenApi categoryAPI() {
        return GroupedOpenApi.builder()
                .group("6-商品分类")
                .pathsToMatch("/admin/categories/**")
                .build();
    }

    @Bean
    public GroupedOpenApi orderAPI() {
        return GroupedOpenApi.builder()
                .group("7-订单管理")
                .pathsToMatch("/admin/orders/**")
                .build();
    }

    @Bean
    public GroupedOpenApi paymentAPI() {
        return GroupedOpenApi.builder()
                .group("8-支付记录")
                .pathsToMatch("/admin/payments/**")
                .build();
    }

    @Bean
    public GroupedOpenApi reviewAPI() {
        return GroupedOpenApi.builder()
                .group("9-评价管理")
                .pathsToMatch("/admin/reviews/**")
                .build();
    }
}
