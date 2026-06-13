package com.zhipin.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.zhipin.mapper")
public class MybatisConfig {

}
