package com.yudi.backend.vo;

/**
 * 登录结果。
 *
 * @param token       JWT，前端存 localStorage，后续请求放在 {@code Authorization: Bearer <token>}
 * @param expiresIn   令牌剩余有效秒数，供前端决定何时主动清理本地状态
 * @param user        用户基本信息（手机号已脱敏，不含口令）
 */
public record LoginVO(String token, long expiresIn, UserVO user) {
}
