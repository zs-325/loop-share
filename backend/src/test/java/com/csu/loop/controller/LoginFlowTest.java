package com.csu.loop.controller;

import com.csu.loop.security.TokenManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 登录与令牌生命周期的端到端验收测试。
 *
 * <p>本机没有 Redis，用<b>内存版 RedisTemplate</b>（@MockBean + ConcurrentHashMap）替换真实 Redis，
 * 从而能真实验证「登录 → 带令牌访问 → 退出 → 原令牌失效」整条链路；
 * 被测的过滤器链、拦截器、TokenManager 均为真实实现。</p>
 */
@SpringBootTest(properties = {
        // 本项目不用 Spring Data Redis 的 Repository，排除它可避免 mock RedisTemplate 时
        // 其内部的 redisKeyValueAdapter 因拿不到 ConnectionFactory 而启动失败
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class LoginFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenManager tokenManager;

    @Autowired
    private ObjectMapper objectMapper;

    /** 用内存 Map 模拟 Redis，使 set/get/expire/delete 行为真实可用。 */
    @MockBean
    private RedisTemplate<String, Object> redisTemplate;

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private void stubRedis() {
        store.clear();
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);
        doAnswer(inv -> store.put(inv.getArgument(0), inv.getArgument(1)))
                .when(ops).set(anyString(), any(), anyLong(), any(TimeUnit.class));
        when(ops.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        when(redisTemplate.delete(anyString())).thenAnswer(inv -> store.remove(inv.getArgument(0)) != null);
        when(redisTemplate.expire(anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
    }

    /** 三个账号分别登录，各自跳到不同首页。 */
    @Test
    void threeRolesJumpToDifferentHome() throws Exception {
        stubRedis();
        expectLoginHome("admin", "/admin/index");
        expectLoginHome("club01", "/club/donation");
        expectLoginHome("student01", "/item/list");
    }

    /** 登录 → 带令牌访问业务接口成功。 */
    @Test
    void loginThenAccessBusinessApi() throws Exception {
        stubRedis();
        String token = login("student01");
        mockMvc.perform(get("/api/test/success").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    /** 清掉令牌后访问业务接口返回 1002。 */
    @Test
    void accessWithoutTokenReturns1002() throws Exception {
        stubRedis();
        mockMvc.perform(get("/api/test/success"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1002));
    }

    /** 退出后原令牌失效。 */
    @Test
    void logoutInvalidatesToken() throws Exception {
        stubRedis();
        String token = login("student01");
        // 退出前：可访问
        mockMvc.perform(get("/api/test/success").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
        // 退出（内部删除 Redis 中的令牌）
        mockMvc.perform(get("/api/logout").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
        // 退出后：原令牌失效
        mockMvc.perform(get("/api/test/success").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(1002));
    }

    /** 账号或密码错误 → 1004。 */
    @Test
    void wrongPasswordReturns1004() throws Exception {
        stubRedis();
        mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student01\",\"password\":\"wrong\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1004));
    }

    /** 账号不存在 → 同样 1004（不区分）。 */
    @Test
    void unknownUserReturns1004() throws Exception {
        stubRedis();
        mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"no_such_user\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1004));
    }

    /* ==================== 辅助 ==================== */

    /** 登录指定账号并断言首页地址。 */
    private void expectLoginHome(String username, String home) throws Exception {
        mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.homePath").value(home))
                .andExpect(jsonPath("$.data.token").exists());
    }

    /** 登录并返回令牌。 */
    private String login(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }
}
