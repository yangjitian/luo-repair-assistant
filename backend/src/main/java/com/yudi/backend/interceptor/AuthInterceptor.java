package com.yudi.backend.interceptor;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.common.LoginUser;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.config.AppJwtProperties;
import com.yudi.backend.config.AppRedisProperties;
import com.yudi.backend.enums.UserRole;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.util.JwtUtils;
import com.yudi.backend.util.RedisKeyUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录鉴权拦截器。
 *
 * <p>一次请求校验三层，缺一不可：
 * <ol>
 *     <li>令牌结构、签名、有效期（JWT 自身）；</li>
 *     <li>Redis 中该用户的登录态是否仍是这个令牌（登出 / 异地登录即时失效）；</li>
 *     <li>访问 {@code /api/v1/admin/**} 时角色必须是 ADMIN。</li>
 * </ol>
 *
 * <p>预检请求直接放行：CorsFilter 在过滤器层已经应答了 OPTIONS，正常情况下不会走到这里，
 * 这一句是兜底——若将来 CORS 被改成非过滤器实现，预检也不会被 401 挡住。
 *
 * <p>拦截器抛出的业务异常由全局异常处理器统一转成 {@code BaseResponse}，
 * 因为 DispatcherServlet 会把 preHandle 的异常交给 HandlerExceptionResolver。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    /** 管理端路径前缀：覆盖 /api/admin/** 及兼容历史 /api/v1/admin/** */
    public static final String ADMIN_PATH_PREFIX = "/api/admin";
    public static final String LEGACY_ADMIN_PATH_PREFIX = "/api/v1/admin";

    /** 免鉴权路径，供 WebMvcConfig 注册 excludePathPatterns 使用 */
    public static final String[] PUBLIC_PATHS = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/email-code",
            "/api/public/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/error",
            "/favicon.ico"
    };

    private final JwtUtils jwtUtils;

    private final StringRedisTemplate stringRedisTemplate;

    private final AppRedisProperties appRedisProperties;

    private final AppJwtProperties appJwtProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String token = resolveToken(request);
        ThrowUtils.throwIf(StrUtil.isBlank(token), ErrorCode.NOT_LOGIN);

        JwtUtils.Payload payload = jwtUtils.parse(token);
        assertLoginStateAlive(payload, token);
        assertAdminIfNeeded(request, payload.role());

        UserContext.set(new LoginUser(payload.userId(), payload.role()));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程复用，必须清理，否则下一个请求会带着上一个用户的身份
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String raw = request.getHeader(appJwtProperties.header());
        String prefix = appJwtProperties.prefix();
        if (StrUtil.isBlank(raw) || !raw.startsWith(prefix)) {
            return null;
        }
        return StrUtil.trim(raw.substring(prefix.length()));
    }

    private void assertLoginStateAlive(JwtUtils.Payload payload, String token) {
        String key = RedisKeyUtils.loginTokenKey(appRedisProperties.keyPrefix(), payload.userId());
        String cachedToken = stringRedisTemplate.opsForValue().get(key);
        // 键不存在：已登出或已过期；键存在但不等于本令牌：同账号在别处重新登录过
        ThrowUtils.throwIf(StrUtil.isBlank(cachedToken), ErrorCode.TOKEN_EXPIRED, "登录状态已失效，请重新登录");
        ThrowUtils.throwIf(!cachedToken.equals(token), ErrorCode.TOKEN_INVALID, "登录状态已失效，请重新登录");
    }

    private void assertAdminIfNeeded(HttpServletRequest request, String role) {
        String uri = request.getRequestURI();
        boolean isAdminPath = uri.equals(ADMIN_PATH_PREFIX)
                || uri.startsWith(ADMIN_PATH_PREFIX + "/")
                || uri.equals(LEGACY_ADMIN_PATH_PREFIX)
                || uri.startsWith(LEGACY_ADMIN_PATH_PREFIX + "/");
        if (!isAdminPath) {
            return;
        }
        ThrowUtils.throwIf(!UserRole.ADMIN.name().equals(role), ErrorCode.NO_PERMISSION, "该接口仅管理员可访问");
    }
}
