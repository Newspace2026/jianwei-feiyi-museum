package com.jianwei.feiyi;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// 项目启动类：内嵌 Tomcat + 自动装配 Spring MVC / MyBatis，默认读取 application.yml 的端口与数据源
@SpringBootApplication
// MyBatis 的 Mapper 只有接口没有实现类，这里按包扫描，由框架在运行时生成代理对象注入到 Service
@MapperScan("com.jianwei.feiyi.mapper")
public class FeiyiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeiyiApplication.class, args);
    }
}
