package com.yudi.backend.util;

import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppJwtProperties;
import com.yudi.backend.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JwtUtils 的纯单元测试：不启动 Spring、不连任何外部服务。
 *
 * <p>之所以给这个类补测试，是因为「exp 声明按秒还是按毫秒」这类约定一旦写错，
 * 编译期发现不了，而人工验证必须启动应用；用一条 1 秒前过期的令牌就能把口径钉住。
 */
class JwtUtilsTest {

    private static final String SECRET = "unit-test-secret-at-least-32-bytes-long";

    private static JwtUtils newJwtUtils(Duration tokenTtl, String secret) {
        return new JwtUtils(new AppJwtProperties("Authorization", "Bearer ", tokenTtl, secret));
    }

    @Test
    void createAndParseRoundTrip() {
        JwtUtils jwtUtils = newJwtUtils(Duration.ofDays(7), SECRET);

        String token = jwtUtils.createToken(42L, "CONSUMER");
        JwtUtils.Payload payload = jwtUtils.parse(token);

        assertEquals(42L, payload.userId());
        assertEquals("CONSUMER", payload.role());
    }

    @Test
    void tokenFromAnotherSecretIsRejected() {
        String token = newJwtUtils(Duration.ofDays(7), SECRET).createToken(1L, "CONSUMER");
        JwtUtils other = newJwtUtils(Duration.ofDays(7), SECRET + "-another-tenant-secret");

        BusinessException ex = assertThrows(BusinessException.class, () -> other.parse(token));
        assertEquals(ErrorCode.TOKEN_INVALID.getCode(), ex.getCode());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtils jwtUtils = newJwtUtils(Duration.ofSeconds(-1), SECRET);
        String token = jwtUtils.createToken(1L, "CONSUMER");

        BusinessException ex = assertThrows(BusinessException.class, () -> jwtUtils.parse(token));
        assertEquals(ErrorCode.TOKEN_EXPIRED.getCode(), ex.getCode());
    }

    @Test
    void malformedTokenIsRejected() {
        JwtUtils jwtUtils = newJwtUtils(Duration.ofDays(7), SECRET);

        BusinessException ex = assertThrows(BusinessException.class, () -> jwtUtils.parse("not-a-jwt"));
        assertEquals(ErrorCode.TOKEN_INVALID.getCode(), ex.getCode());
    }
}
