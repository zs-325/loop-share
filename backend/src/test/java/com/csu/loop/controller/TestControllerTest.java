package com.csu.loop.controller;

import com.csu.loop.security.LoginUser;
import com.csu.loop.security.TokenManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证统一返回与全局异常处理：三种端点返回的 JSON 结构一致，都形如 {{code, msg, data}}。
 *
 * <p>这些端点不在登录白名单内，需带令牌访问；令牌由 {@link TokenManager} 直接签发，
 * 不依赖登录接口。本机 Redis 未启动时走签名降级通道，用例依旧可跑。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class TestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenManager tokenManager;

    /** 成功：code=0、msg=ok、data 有值。 */
    @Test
    void success() throws Exception {
        mockMvc.perform(get("/api/test/success").header("Authorization", token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("ok"))
                .andExpect(jsonPath("$.data").exists());
    }

    /** 参数错误：code=1001、msg 提示缺参、无 data 字段。 */
    @Test
    void paramError() throws Exception {
        mockMvc.perform(get("/api/test/param").header("Authorization", token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.msg").exists())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    /** 系统异常：code=3001、msg 为统一兜底文案、无 data 字段。 */
    @Test
    void systemError() throws Exception {
        mockMvc.perform(get("/api/test/error").header("Authorization", token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3001))
                .andExpect(jsonPath("$.msg").value("系统繁忙，请稍后重试"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    /** 签发一个用于测试的令牌。 */
    private String token() {
        return "Bearer " + tokenManager.issue(new LoginUser(4, "student", "中南大学"));
    }
}
