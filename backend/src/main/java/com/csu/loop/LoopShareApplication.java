package com.csu.loop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 校园闲置互助流转平台 - 后端启动类。
 *
 * <p>{@code @SpringBootApplication} 是一个组合注解，等价于
 * {@code @Configuration + @EnableAutoConfiguration + @ComponentScan}，
 * 会自动扫描 com.csu.loop 及其子包下的 Bean。</p>
 *
 * <p>{@code exclude} 排除了 Spring Security 的默认用户自动配置：
 * 它会在启动时生成一个随机密码并打印 "Using generated security password: ..."，
 * 而这个项目是前后端分离 + Token 认证，根本用不到这个内存用户，
 * 留着只会让启动日志变得让人困惑。</p>
 *
 * <p>{@code @MapperScan} 告诉 MyBatis 去哪里找 Mapper 接口，
 * 这样每个 Mapper 接口就不必逐个写 {@code @Mapper} 注解了。
 * 骨架阶段 mapper 包还是空的，启动时会有一条 "No MyBatis mapper was found" 的
 * WARN，属于正常现象，写下第一个 Mapper 接口后自动消失。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan("com.csu.loop.mapper")
@EnableScheduling
public class LoopShareApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoopShareApplication.class, args);
    }
}
