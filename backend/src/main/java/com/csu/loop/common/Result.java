package com.csu.loop.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

/**
 * 统一响应结果包装类。
 *
 * <p>所有 Controller 的返回值都用它包一层，前端拿到的 JSON 结构永远是
 * {@code {"code":0,"msg":"ok","data":...}}，便于统一处理成功/失败。</p>
 *
 * <p>静态工厂：{@link #ok()}、{@link #ok(Object)}、{@link #fail(int, String)}、
 * {@link #fail(int)}，调用方不要手写 {@code new Result(...)}。</p>
 *
 * <p>{@code @JsonInclude(NON_NULL)} 表示 {@code data} 为 null 时不出现在 JSON 里，
 * 所以 {@link #ok()} 序列化出来正好是 {@code {"code":0,"msg":"ok"}}。</p>
 *
 * @param <T> 业务数据的类型
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> implements Serializable {

    /** 序列化版本号：类结构变化时手动递增，避免反序列化不兼容。 */
    private static final long serialVersionUID = 1L;

    /** 业务状态码：0 表示成功，非 0 表示失败（见 {@link ErrorCode}）。 */
    private Integer code;

    /** 提示信息：成功为 "ok"，失败为具体原因。 */
    private String msg;

    /** 业务数据：失败时通常为 null。 */
    private T data;

    /** 无参构造：Jackson 反序列化需要，手写以保证规范。 */
    public Result() {
    }

    public Result(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    /* ==================== 静态工厂方法：调用方不用 new ==================== */

    /** 成功，不带数据。 */
    public static <T> Result<T> ok() {
        return new Result<>(ErrorCode.SUCCESS, ErrorCode.msgOf(ErrorCode.SUCCESS), null);
    }

    /** 成功，带数据。 */
    public static <T> Result<T> ok(T data) {
        return new Result<>(ErrorCode.SUCCESS, ErrorCode.msgOf(ErrorCode.SUCCESS), data);
    }

    /** 失败，使用错误码自带的默认提示语。 */
    public static <T> Result<T> fail(int code) {
        return new Result<>(code, ErrorCode.msgOf(code), null);
    }

    /** 失败，自定义提示信息。 */
    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }

    /* ==================== 手写 getter / setter ====================
       课程要求不使用 Lombok，目的是让大家理解 JavaBean 的约定：
       私有字段 + 公开访问器 + 无参构造，Jackson 才能正确序列化。 */

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    /**
     * 是否成功：业务层需要判断时可直接调用。
     *
     * <p>注意这里加了 {@code @JsonIgnore}。Jackson 会把所有 getXxx / isXxx 方法
     * 当成属性去序列化，不加注解的话响应体里会凭空多出一个 {@code "success":true}
     * 字段，跟约定的三字段格式不一致。</p>
     */
    @JsonIgnore
    public boolean isSuccess() {
        return Integer.valueOf(ErrorCode.SUCCESS).equals(this.code);
    }

    @Override
    public String toString() {
        return "Result{code=" + code + ", msg='" + msg + "', data=" + data + '}';
    }
}
