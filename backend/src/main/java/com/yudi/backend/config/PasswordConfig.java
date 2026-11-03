package com.yudi.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码编码器。
 *
 * <p>只引入 spring-security-crypto 这一个工具 jar，不引入 spring-boot-starter-security：
 * 项目没有 SecurityFilterChain、没有 SecurityContext、没有自动配置进入请求链路，
 * 鉴权完全由 {@link com.yudi.backend.interceptor.AuthInterceptor} 负责。
 *
 * <p>选 BCryptPasswordEncoder 而不是 Hutool 的 BCrypt，是 RULES.md §4 的硬性约定；
 * 两者产出的哈希格式（$2a$）互相兼容，只是 API 由框架提供更便于后续替换强度参数。
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
