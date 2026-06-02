package com.example.smartmall.common.mybatisplus;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;import org.springframework.context.annotation.Configuration;

@Configuration // 标记这是一个配置类
@MapperScan("com.example.smartmall.common.mapper")
public class MybatisPlusConfigureation {
}
