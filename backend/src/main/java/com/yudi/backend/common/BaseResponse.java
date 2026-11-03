package com.yudi.backend.common;

/**
 *
 * <p>成功与失败共用同一结构：成功时 {@code code} 为 200，失败时 {@code code} 为
 * {@link ErrorCode} 中的码值。业务代码只构造成功响应（{@link #success(Object)}），
 * 失败响应一律由全局异常处理器统一生成，禁止在 Controller / Service 中手工拼装。
 *
 * @param code    业务状态码，语义与 HTTP 状态码一致
 * @param message 可直接展示给终端用户的提示
 * @param data    业务数据，失败时为 {@code null}
 * @param <T>     业务数据类型
 */
public record BaseResponse<T>(Integer code, String message, T data) {

    private static final int SUCCESS_CODE = 200;

    private static final String SUCCESS_MESSAGE = "操作成功";

    public static <T> BaseResponse<T> success(T data) {
        return new BaseResponse<>(SUCCESS_CODE, SUCCESS_MESSAGE, data);
    }

    public static <T> BaseResponse<T> success() {
        return new BaseResponse<>(SUCCESS_CODE, SUCCESS_MESSAGE, null);
    }

    public static <T> BaseResponse<T> error(Integer code, String message) {
        return new BaseResponse<>(code, message, null);
    }
}
