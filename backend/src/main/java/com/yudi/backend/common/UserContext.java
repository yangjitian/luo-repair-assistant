package com.yudi.backend.common;

import com.yudi.backend.exception.ThrowUtils;

/**
 * 请求级登录身份容器（ThreadLocal）。
 *
 * <p>由 {@code AuthInterceptor} 在 preHandle 写入、afterCompletion 清理；
 * 业务层通过 {@link #require()} 取当前用户，拿不到即说明接口没走鉴权，按未登录处理。
 *
 * <p>用 ThreadLocal 而不是往 Controller 方法里塞参数：后续每个写接口都要 userId，
 * 逐层传递会污染 service 签名。代价是异步线程里取不到，将来若引入异步需显式传递。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    /**
     * 取当前登录用户，未登录直接抛业务异常。
     */
    public static LoginUser require() {
        LoginUser loginUser = HOLDER.get();
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN);
        return loginUser;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
