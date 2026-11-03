package com.yudi.backend.util;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppJwtProperties;
import com.yudi.backend.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/**
 * JWT 签发与校验（Hutool hutool-jwt，HS256）。
 *
 * <p>令牌里只放三样东西：userId、role、iat/exp。不放昵称、手机号等可变量，
 * 避免令牌变成「过期的用户快照」——需要用户信息时走 {@code /me} 实时查库。
 *
 * <p>时间戳统一用 {@code Instant.now().getEpochSecond()} 显式写入 {@code exp} 声明，
 * 不走 {@code setExpiresAt(Date)}：一是避免 java.util.Date 与毫秒/秒换算的歧义，
 * 二是让签发与校验两侧对同一字段的口径完全对称。
 */
@Component
public class JwtUtils {

    private static final String CLAIM_USER_ID = "userId";

    private static final String CLAIM_ROLE = "role";

    private static final String CLAIM_EXPIRES_AT = "exp";

    private final byte[] key;

    private final Duration tokenTtl;

    public JwtUtils(AppJwtProperties properties) {
        this.key = properties.secret().getBytes(StandardCharsets.UTF_8);
        this.tokenTtl = properties.tokenTtl();
    }

    /**
     * 令牌有效期，Redis 登录态的 TTL 必须与它一致。
     */
    public Duration tokenTtl() {
        return tokenTtl;
    }

    public String createToken(Long userId, String role) {
        long issuedAt = Instant.now().getEpochSecond();
        JWT jwt = JWT.create()
                .setPayload(CLAIM_USER_ID, userId)
                .setPayload(CLAIM_ROLE, role)
                .setPayload("iat", issuedAt)
                .setPayload(CLAIM_EXPIRES_AT, issuedAt + tokenTtl.toSeconds());
        return jwt.setKey(key).sign();
    }

    /**
     * 校验签名与有效期，返回令牌内的身份信息。
     *
     * <p>签名不合法、结构损坏 → {@code TOKEN_INVALID}；签名合法但已过期 → {@code TOKEN_EXPIRED}。
     * 两者对前端都意味着「需要重新登录」，分开只是为了日志可读。
     */
    public Payload parse(String token) {
        JWT jwt;
        try {
            jwt = JWTUtil.parseToken(token);
        } catch (Exception e) {
            // 解析失败的具体原因（分隔符、Base64、JSON）对调用方无意义，只保留 cause 供排查
            throw new BusinessException(ErrorCode.TOKEN_INVALID, ErrorCode.TOKEN_INVALID.getMessage(), e);
        }
        if (!jwt.setKey(key).verify()) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }

        Long expiresAt = Convert.toLong(jwt.getPayload(CLAIM_EXPIRES_AT));
        if (expiresAt == null || Instant.now().getEpochSecond() > expiresAt) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }

        Long userId = Convert.toLong(jwt.getPayload(CLAIM_USER_ID));
        String role = Convert.toStr(jwt.getPayload(CLAIM_ROLE));
        if (userId == null || StrUtil.isBlank(role)) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
        return new Payload(userId, role);
    }

    /**
     * 令牌载荷，只承载鉴权所需的最小身份信息。
     */
    public record Payload(Long userId, String role) {
    }
}
