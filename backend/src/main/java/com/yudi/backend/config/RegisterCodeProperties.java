package com.yudi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 注册验证码策略。
 *
 * @param length         验证码位数
 * @param ttl            有效期，同时作为 Redis 验证码键的 TTL
 * @param resendInterval 同一邮箱两次发送之间的最小间隔，防刷
 */
@ConfigurationProperties(prefix = "app.register-code")
public record RegisterCodeProperties(int length, Duration ttl, Duration resendInterval) {
}
