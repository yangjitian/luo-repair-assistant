package com.yudi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Redis 键空间配置。
 *
 * <p>RULES.md §2 要求所有键统一带前缀，避免与同一 Redis 实例上的其他应用键冲突。
 *
 * @param keyPrefix 键前缀，例如 {@code luo-repair}，最终键形如 {@code luo-repair:login:token:1}
 */
@ConfigurationProperties(prefix = "app.redis")
public record AppRedisProperties(String keyPrefix) {
}
