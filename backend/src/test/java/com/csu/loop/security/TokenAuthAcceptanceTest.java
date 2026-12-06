package com.csu.loop.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 令牌登录态与跨域的端到端验收测试。
 *
 * <p>使用完整 Spring 上下文与真实过滤器链（Security + TokenAuthFilter + LoginInterceptor）。
 * 本机 Redis 未启动，恰好覆盖「Redis 不可用 → 签名降级」路径：签发时写 Redis 失败被吞掉，
 * 校验时降级为验签，接口仍可用、不 500。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class TokenAuthAcceptanceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenManager tokenManager;

    /** 未带令牌访问业务接口 → code=1002。 */
    @Test
    void noTokenReturns1002() throws Exception {
        mockMvc.perform(get("/api/test/success"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1002))
                .andExpect(jsonPath("$.msg").value("未登录或登录已过期"));
    }

    /** 带正确令牌访问业务接口 → code=0。 */
    @Test
    void validTokenAllowsAccess() throws Exception {
        String token = tokenManager.issue(new LoginUser(4, "student", "中南大学"));
        mockMvc.perform(get("/api/test/success").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value("统一返回验证成功"));
    }

    /** 白名单接口无需令牌即可访问（此处断言走到了业务：返回 0 或 1001，而非 1002）。 */
    @Test
    void whiteListAccessibleWithoutToken() throws Exception {
        // /api/dict/** 在白名单；无对应 Controller 时由兜底异常处理，code 不为 1002 即证明放行
        mockMvc.perform(get("/api/dict/condition"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.not(1002)));
    }

    /** 跨域预检返回 200，并回显放行的前端域名与请求头。 */
    @Test
    void corsPreflightReturns200() throws Exception {
        mockMvc.perform(options("/api/test/success")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }
}
