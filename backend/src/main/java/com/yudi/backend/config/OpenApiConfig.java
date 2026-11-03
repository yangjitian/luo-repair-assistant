package com.yudi.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档元信息。
 *
 * <p>使用 springdoc-openapi 官方 starter（Knife4j 4.5.0 基于 Spring Boot 3 / springdoc 2.x，
 * 没有支持 Boot 4 的版本）。文档开关由 application.yml 的 {@code springdoc.*.enabled} 控制，
 * 只在 local profile 打开，因此本 Bean 常驻但不会在非 local 环境暴露路径。
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI appOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("个人消费品保修识别与维修决策系统 · API")
                        .version("v1")
                        .description("MVP 后端接口。除注册、登录外，其余接口需在 Authorization 头携带 Bearer 令牌。"))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
