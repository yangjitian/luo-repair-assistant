package com.yudi.backend.exception;

import com.yudi.backend.common.ErrorCode;

/**
 * 唯一的业务异常类型。
 *
 * <p>全项目不允许出现 {@code VoucherException}、{@code MerchantException} 这类按业务模块派生的子类：
 * 所有业务失败的差异只体现在 {@link ErrorCode} 上，处理策略（HTTP 状态、日志级别、响应结构）完全一致。
 * 新增一种业务错误 = 在 {@code ErrorCode} 中加一个枚举值，不新增异常类。
 *
 * <p>本类只承载 {@code code} 与 {@code message}，不做任何业务判断，也不负责构造响应。
 * 常规场景请通过 {@link ThrowUtils#throwIf} 抛出，不要直接 {@code new}。
 *
 * <p>message 不单独声明字段，直接交给 {@link RuntimeException#getMessage()}，
 * 避免遮蔽父类语义、也保证与堆栈信息天然一致。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final Integer code;

    /**
     * 使用枚举自带的默认文案，调用处不再重复写同一句话。
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * 同一码值在不同场景需要不同措辞时使用。
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * 翻译外部异常时使用：对外 message 保持脱敏，同时保留原始异常链供排查。
     */
    public BusinessException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.code = errorCode.getCode();
    }

    public Integer getCode() {
        return code;
    }
}
