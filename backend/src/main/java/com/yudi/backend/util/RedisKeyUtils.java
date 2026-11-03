package com.yudi.backend.util;

import cn.hutool.core.util.StrUtil;

/**
 * Redis 键构造器。
 *
 * <p>集中在一个类里，是为了让「所有键都带 app.redis.key-prefix 前缀」这条约束（RULES.md §2）
 * 只在一个地方被执行，业务代码不拼接字符串。键的完整形态示例：
 * {@code luo-repair:login:token:1}。
 */
public final class RedisKeyUtils {

    private static final String LOGIN_TOKEN = "login:token:";

    private static final String REGISTER_CODE = "register:code:";

    private static final String REGISTER_CODE_LIMIT = "register:code:limit:";

    private static final String SEPARATOR = ":";

    private RedisKeyUtils() {
    }

    /**
     * 用户登录态：key 为「前缀 + login:token: + userId」，value 为当前有效令牌。
     */
    public static String loginTokenKey(String keyPrefix, Long userId) {
        return StrUtil.join(SEPARATOR, keyPrefix, LOGIN_TOKEN + userId);
    }

    /**
     * 注册验证码：key 为「前缀 + register:code: + 小写邮箱」，value 为验证码，TTL 即有效期。
     */
    public static String registerCodeKey(String keyPrefix, String userAccount) {
        return StrUtil.join(SEPARATOR, keyPrefix, REGISTER_CODE + userAccount);
    }

    /**
     * 注册验证码的发送冷却键：存在即表示还在冷却期。
     */
    public static String registerCodeLimitKey(String keyPrefix, String userAccount) {
        return StrUtil.join(SEPARATOR, keyPrefix, REGISTER_CODE_LIMIT + userAccount);
    }
}
