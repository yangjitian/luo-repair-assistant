package com.yudi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 跨域配置。
 *
 * <p>来源列表写在 application.yml（非敏感），不允许用 {@code "*"} 与 allowCredentials=true 组合。
 *
 * @param allowedOrigins   允许的前端来源，如 http://localhost:5171
 * @param allowedMethods   允许的 HTTP 方法
 * @param allowedHeaders   允许的请求头，必须含 Authorization
 * @param allowCredentials 是否允许携带 Cookie；本系统用 Bearer 令牌，保持 false
 * @param maxAge           预检结果缓存秒数
 */
@ConfigurationProperties(prefix = "app.cors")
public record AppCorsProperties(
        List<String> allowedOrigins,
        List<String> allowedMethods,
        List<String> allowedHeaders,
        boolean allowCredentials,
        Long maxAge) {
}
