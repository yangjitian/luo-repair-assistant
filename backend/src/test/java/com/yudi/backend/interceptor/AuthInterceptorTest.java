package com.yudi.backend.interceptor;

import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.config.AppJwtProperties;
import com.yudi.backend.config.AppRedisProperties;
import com.yudi.backend.enums.UserRole;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 鉴权拦截器测试（覆盖用例 1、2：未登录 401 与普通用户访问 403）。
 */
@ExtendWith(MockitoExtension.class)
class AuthInterceptorTest {

    @Mock
    private JwtUtils jwtUtils;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private AuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        AppJwtProperties jwtProps = new AppJwtProperties("Authorization", "Bearer ", java.time.Duration.ofDays(1), "test-secret");
        AppRedisProperties redisProps = new AppRedisProperties("luo:test:");
        interceptor = new AuthInterceptor(jwtUtils, stringRedisTemplate, redisProps, jwtProps);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("用例 1: CONSUMER 访问 GET /api/admin/brands -> 403 NO_PERMISSION")
    void case01_consumerAccessAdmin_throws403() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/brands");
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtUtils.parse("valid-token")).thenReturn(new JwtUtils.Payload(1001L, UserRole.CONSUMER.name()));
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("valid-token");

        BusinessException ex = assertThrows(BusinessException.class, () ->
                interceptor.preHandle(request, response, new Object())
        );

        assertEquals(ErrorCode.NO_PERMISSION.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 2: 未登录访问 /api/admin/** -> 401 NOT_LOGIN")
    void case02_unauthenticatedAccessAdmin_throws401() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/models");
        MockHttpServletResponse response = new MockHttpServletResponse();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                interceptor.preHandle(request, response, new Object())
        );

        assertEquals(ErrorCode.NOT_LOGIN.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("ADMIN 访问 /api/admin/dashboard/overview -> 放行且装配 UserContext")
    void adminAccessAdmin_passesAndSetsUserContext() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/dashboard/overview");
        request.addHeader("Authorization", "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtUtils.parse("admin-token")).thenReturn(new JwtUtils.Payload(1L, UserRole.ADMIN.name()));
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("admin-token");

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertNotNull(UserContext.get());
        assertEquals(1L, UserContext.get().userId());
        assertEquals(UserRole.ADMIN.name(), UserContext.get().role());
    }
}
