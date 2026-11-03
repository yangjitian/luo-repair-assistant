package com.yudi.backend.exception;

import com.yudi.backend.common.ErrorCode;

/**
 * 把"条件判断"翻译成"抛出异常"的唯一入口。
 *
 * <p>业务代码只回答两个问题：什么条件算失败、失败对应哪个错误码；
 * 怎么构造异常、构造几个构造器、要不要带 cause，全部收口在这里。
 * 因此后续要给所有业务异常补 traceId、补 cause 或做国际化，只改本类一处。
 *
 * <p>方法名只有 {@code throwIf}，语义固定为"条件为真则抛"。
 * 不提供 {@code throwIfNot} / {@code throwIfNull} / {@code throwIfBlank} —— 条件形态是无界的，
 * 判定权属于调用方（{@code x == null}、{@code StringUtils.hasText(x)}、{@code list.isEmpty()}），
 * 需要否定条件时在调用处直接取反。
 *
 * <p>参数顺序固定为 {@code condition} → 错误码 → 场景化 message，与"若……则抛……"的阅读顺序一致，
 * 也与 Spring 的 {@code Assert.isTrue(boolean, String)} 保持一致。
 *
 * <p>典型用法：
 * <pre>{@code
 * // 复用枚举默认文案
 * ThrowUtils.throwIf(asset == null, ErrorCode.ASSET_NOT_FOUND);
 *
 * // 同一码值需要更具体的场景说明
 * ThrowUtils.throwIf(voucher.getSize() > MAX_FILE_SIZE,
 *         ErrorCode.PARAMETER_ERROR, "凭证文件不能超过 10MB");
 *
 * // 结果判定：否定条件直接取反
 * boolean saved = saveQuote(quote);
 * ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_FAILED, "提交报价失败");
 *
 * // 需要抛出非业务异常时，用接收 RuntimeException 的原语
 * ThrowUtils.throwIf(status == null, new IllegalStateException("未处理的核验状态: " + verdict));
 * }</pre>
 */
public final class ThrowUtils {

    private ThrowUtils() {
    }

    /**
     * 原语：接收任意运行时异常。
     *
     * <p>给非业务异常留的正规出口（{@link IllegalStateException} 等），
     * 保证"所有抛出行为"仍然收口在一个类里。
     */
    public static void throwIf(boolean condition, RuntimeException runtimeException) {
        if (condition) {
            throw runtimeException;
        }
    }

    /**
     * 条件成立时抛出业务异常，message 取枚举默认文案。
     */
    public static void throwIf(boolean condition, ErrorCode errorCode) {
        if (condition) {
            throw new BusinessException(errorCode);
        }
    }

    /**
     * 条件成立时抛出业务异常，并使用场景化 message 覆盖枚举默认文案。
     */
    public static void throwIf(boolean condition, ErrorCode errorCode, String message) {
        if (condition) {
            throw new BusinessException(errorCode, message);
        }
    }
}
