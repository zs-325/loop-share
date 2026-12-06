package com.csu.loop.exception;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器。
 *
 * <p>{@code @RestControllerAdvice} = {@code @ControllerAdvice + @ResponseBody}，
 * 会拦截所有 Controller 抛出的异常，在这里统一转成 {@link Result} JSON，
 * 前端就永远能拿到统一格式，不用处理 Tomcat 默认的错误页。</p>
 *
 * <p>约定：Controller 里<b>不写 try/catch</b>，异常一律往上抛，由这里兜底。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常：属于"预期内"的失败，用 warn 级别记录即可，不打印堆栈。
     * 返回异常自带的 code 与 msg。
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException e, HttpServletRequest request) {
        log.warn("业务异常 uri={} code={} msg={}", request.getRequestURI(), e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验失败：@RequestBody + @Valid 触发的是 MethodArgumentNotValidException，
     * 表单绑定失败触发的是 BindException，两者都要处理，统一映射为 1001。
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValidException(BindException e, HttpServletRequest request) {
        // 把所有字段的错误拼成一句 "字段名: 错误原因"，多个错误用分号隔开
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败 uri={} detail={}", request.getRequestURI(), detail);
        return Result.fail(ErrorCode.PARAM_ERROR, detail);
    }

    /**
     * 缺少必填的请求参数，比如 @RequestParam(required = true) 没传。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParam(MissingServletRequestParameterException e,
                                           HttpServletRequest request) {
        log.warn("缺少请求参数 uri={} param={}", request.getRequestURI(), e.getParameterName());
        return Result.fail(ErrorCode.PARAM_ERROR, "缺少必填参数: " + e.getParameterName());
    }

    /**
     * 唯一索引冲突（重复提交）：识别为重复操作，返回友好提示。
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicateKey(DuplicateKeyException e, HttpServletRequest request) {
        log.warn("唯一索引冲突 uri={} msg={}", request.getRequestURI(), e.getMessage());
        return Result.fail(ErrorCode.DUPLICATE);
    }

    /**
     * 上传文件超出大小限制。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUpload(MaxUploadSizeExceededException e, HttpServletRequest request) {
        log.warn("上传超限 uri={} msg={}", request.getRequestURI(), e.getMessage());
        return Result.fail(ErrorCode.IMAGE_LIMIT);
    }

    /**
     * 权限不足（角色不符或越权访问他人资源）。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException e, HttpServletRequest request) {
        log.warn("越权访问 uri={} msg={}", request.getRequestURI(), e.getMessage());
        return Result.fail(ErrorCode.FORBIDDEN);
    }

    /**
     * 兜底异常：任何没被上面捕获的异常都落到这里。
     * 对外只返回 3001「系统繁忙」，堆栈打到 error 日志里供排查——避免把内部实现暴露给前端。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("系统异常 uri={}", request.getRequestURI(), e);
        return Result.fail(ErrorCode.SYSTEM_ERROR);
    }
}
