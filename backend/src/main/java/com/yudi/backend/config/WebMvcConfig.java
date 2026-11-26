package com.yudi.backend.config;

import com.yudi.backend.interceptor.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 层装配：注册鉴权拦截器。
 *
 * <p>采用「拦截全部 + 排除白名单」而不是「只拦截业务路径」：后者每加一个接口都要回来改配置，
 * 一旦漏加就是未鉴权接口；前者漏加白名单只会导致接口调不通，方向更安全。
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(AuthInterceptor.PUBLIC_PATHS);
    }
}
