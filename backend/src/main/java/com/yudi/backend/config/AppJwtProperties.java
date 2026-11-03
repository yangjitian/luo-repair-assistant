package com.yudi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * JWT 相关配置。
 *
 * @param header   携带令牌的请求头名，默认 {@code Authorization}
 * @param prefix   令牌前缀，含尾部空格，例如 {@code "Bearer "}
 * @param tokenTtl 令牌有效期，JWT 的 exp 与 Redis 登录态的 TTL 共用此值
 * @param secret   HS256 签名密钥（敏感，只在 application-local.yml 中提供）
 */
@ConfigurationProperties(prefix = "app.jwt")
public record AppJwtProperties(String header, String prefix, Duration tokenTtl, String secret) {
}
