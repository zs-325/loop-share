package com.csu.loop.exception;

/**
 * 业务异常。
 *
 * <p>Service 层遇到"业务规则不满足"的情况时抛这个异常，
 * 由 {@link GlobalExceptionHandler} 统一捕获并转成 JSON 响应，
 * 这样 Service 里就不用到处写 if-else 拼装返回值。</p>
 *
 * <p>用法：{@code throw new BizException(ErrorCode.ITEM_TAKEN)} 或
 * {@code throw new BizException(ErrorCode.PRICE_INVALID, "价格不能超过同类均价 3 倍")}。</p>
 *
 * <p>继承 RuntimeException 而不是 Exception，是为了避免到处声明 throws，
 * 同时也保证 Spring 的事务默认能正常回滚。</p>
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码（见 com.csu.loop.common.ErrorCode） */
    private final Integer code;

    /** 只给错误码，提示语用 ErrorCode 的默认值。 */
    public BizException(int code) {
        super(com.csu.loop.common.ErrorCode.msgOf(code));
        this.code = code;
    }

    /** 错误码 + 自定义提示语，用于需要更具体说明的场景。 */
    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
