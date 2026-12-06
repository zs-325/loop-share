package com.csu.loop.controller;

import com.csu.loop.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统一返回与全局异常处理的验证接口。
 *
 * <p>仅用于联调阶段验证「三种响应体的 JSON 结构一致」，都形如
 * {code, msg, data}；不属于业务接口，上线前应删除。</p>
 *
 * <p>三个端点都在 Spring Security 的受保护路径下（未加入白名单），
 * 需携带登录令牌访问；未登录时由 RestAuthenticationEntryPoint 统一返回
 * code=1002，结构同样一致。</p>
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    /** 成功：GET /api/test/success，返回 code=0、msg=ok、data 为一段文本。 */
    @GetMapping("/success")
    public Result<String> success() {
        return Result.ok("统一返回验证成功");
    }

    /**
     * 参数错误：GET /api/test/param?name=xxx。
     *
     * <p>不传 name 时触发 MissingServletRequestParameterException，
     * 由 GlobalExceptionHandler 兜底返回 code=1001。</p>
     */
    @GetMapping("/param")
    public Result<String> param(@RequestParam("name") String name) {
        return Result.ok("收到参数: " + name);
    }

    /**
     * 系统异常：GET /api/test/error。
     *
     * <p>故意抛出未捕获异常，由 GlobalExceptionHandler 兜底返回 code=3001，
     * 对外不暴露堆栈。</p>
     */
    @GetMapping("/error")
    public Result<Void> error() {
        // 模拟代码缺陷导致的未预期异常；Controller 内不写 try/catch
        throw new IllegalStateException("模拟系统异常");
    }
}
