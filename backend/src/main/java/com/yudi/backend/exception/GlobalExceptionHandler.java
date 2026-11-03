package com.yudi.backend.exception;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理器：异常 → {@link BaseResponse} 的唯一转换点。
 *
 * <p>职责边界：
 * <ul>
 *     <li>业务异常：WARN 日志、不打堆栈（它是预期内的流程分支），按码值返回对应 HTTP 状态。</li>
 *     <li>客户端异常（参数校验、请求体格式、类型转换）：WARN 日志，返回 400，文案取框架给出的可读信息。</li>
 *     <li>未预期异常：ERROR 日志并保留堆栈，对外只返回通用文案，绝不回显 {@code e.getMessage()}。</li>
 * </ul>
 *
 * <p>HTTP 状态码直接由业务码决定（400/401/403/404/500），响应体始终是
 * {@link BaseResponse}，因此前端既可以按 HTTP 状态做统一拦截，也可以按 body 中的 code 做业务分支，
 * 两种方式看到的是同一个码。
 *
 * <p>handler 的匹配由异常类型的继承距离决定，与源码中的声明顺序无关，
 * 因此不要通过调整方法顺序来解决 handler 冲突。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常：对外返回码值与脱敏文案。
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<BaseResponse<Void>> handleBusinessException(BusinessException e) {
        if (e.getCause() == null) {
            log.warn("业务异常：code={}, message={}", e.getCode(), e.getMessage());
        } else {
            // 仅在异常被翻译过（保留了原始 cause）时输出堆栈，便于定位第三方或 IO 失败
            log.warn("业务异常：code={}, message={}", e.getCode(), e.getMessage(), e.getCause());
        }
        return build(resolveHttpStatus(e.getCode()), e.getCode(), e.getMessage());
    }

    /**
     * 请求体 {@code @Valid} 校验失败。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String message = firstFieldErrorMessage(e.getBindingResult());
        log.warn("请求参数校验失败：{}", message);
        return build(HttpStatus.BAD_REQUEST, ErrorCode.PARAMETER_INVALID.getCode(), message);
    }

    /**
     * 表单 / 查询参数绑定校验失败。
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<BaseResponse<Void>> handleBindException(BindException e) {
        String message = firstFieldErrorMessage(e.getBindingResult());
        log.warn("请求参数绑定失败：{}", message);
        return build(HttpStatus.BAD_REQUEST, ErrorCode.PARAMETER_INVALID.getCode(), message);
    }

    /**
     * 请求体不是合法 JSON，或字段类型无法反序列化。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<BaseResponse<Void>> handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败：{}", e.getMessage());
        return build(HttpStatus.BAD_REQUEST, ErrorCode.PARAMETER_INVALID.getCode(), "请求体格式错误，请检查 JSON 格式");
    }

    /**
     * 缺少必要的请求参数。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<BaseResponse<Void>> handleMissingServletRequestParameter(
            MissingServletRequestParameterException e) {
        log.warn("缺少请求参数：{}", e.getParameterName());
        return build(HttpStatus.BAD_REQUEST, ErrorCode.PARAMETER_NULL.getCode(),
                "缺少必要参数：" + e.getParameterName());
    }

    /**
     * 路径参数 / 查询参数类型不匹配。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<BaseResponse<Void>> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("请求参数类型不匹配：name={}, value={}", e.getName(), e.getValue());
        return build(HttpStatus.BAD_REQUEST, ErrorCode.PARAMETER_INVALID.getCode(),
                "参数格式不正确：" + e.getName());
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<BaseResponse<Void>> handleNoResourceFound(org.springframework.web.servlet.resource.NoResourceFoundException e) {
        log.warn("资源未找到：{}", e.getResourcePath());
        return build(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND.getCode(), "请求的接口不存在");
    }

    /**
     * 未预期的运行时异常（含 NPE、状态非法等代码缺陷）。
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<BaseResponse<Void>> handleRuntimeException(RuntimeException e) {
        log.error("未预期的运行时异常：{}", e.getMessage(), e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.SYSTEM_ERROR.getCode(),
                ErrorCode.SYSTEM_ERROR.getMessage());
    }

    /**
     * 兜底：保证任何未被上面覆盖的异常也返回统一结构，而不是框架默认错误页。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse<Void>> handleException(Exception e) {
        log.error("未预期的系统异常：{}", e.getMessage(), e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.SYSTEM_ERROR.getCode(),
                ErrorCode.SYSTEM_ERROR.getMessage());
    }

    private static String firstFieldErrorMessage(BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError == null || fieldError.getDefaultMessage() == null
                || fieldError.getDefaultMessage().isBlank()) {
            return ErrorCode.PARAMETER_INVALID.getMessage();
        }
        return fieldError.getDefaultMessage();
    }

    private static ResponseEntity<BaseResponse<Void>> build(HttpStatus status, Integer code, String message) {
        BaseResponse<Void> body = BaseResponse.error(code, message);
        return ResponseEntity.status(status).body(body);
    }

    /**
     * 业务码本身已按 HTTP 语义分段，这里做一次显式映射，避免把内部码值原样当作 HTTP 状态透出。
     */
    private static HttpStatus resolveHttpStatus(Integer code) {
        if (code == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return switch (code) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 403 -> HttpStatus.FORBIDDEN;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
