package com.yudi.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 全局跨域配置。
 *
 * <p>用 {@link CorsFilter}（Servlet 过滤器）而不是 {@code WebMvcConfigurer#addCorsMappings}：
 * 过滤器在 DispatcherServlet 之前执行，预检请求会被它直接应答，不会走到鉴权拦截器，
 * 因此「CORS 先于鉴权生效」是结构性保证，而不是靠拦截器里再判断一次 OPTIONS。
 *
 * <p>{@code @Order(HIGHEST_PRECEDENCE)} 让它在所有业务过滤器之前注册。
 */
@Configuration
@RequiredArgsConstructor
public class CorsConfig {

    private final AppCorsProperties corsProperties;

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public CorsFilter corsFilter() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.allowedOrigins());
        configuration.setAllowedMethods(corsProperties.allowedMethods());
        configuration.setAllowedHeaders(corsProperties.allowedHeaders());
        configuration.setAllowCredentials(corsProperties.allowCredentials());
        configuration.setMaxAge(corsProperties.maxAge());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return new CorsFilter(source);
    }
}
