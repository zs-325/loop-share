package com.csu.loop.security;

import com.csu.loop.config.RedisKey;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TokenManager 单元测试：覆盖签发、解析、续期、删除，以及 Redis 不可用时的签名降级。
 *
 * <p>用 Mockito 模拟 RedisTemplate，不依赖真实 Redis，因此本机不启动 Redis 也能跑。</p>
 */
class TokenManagerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 正常路径：签发写入 Redis，解析时以 Redis 中的值为准。 */
    @Test
    @SuppressWarnings("unchecked")
    void issueAndResolveViaRedis() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        LoginUser alice = new LoginUser(7, "student", "中南大学");
        when(ops.get(anyString())).thenReturn(alice);

        TokenManager manager = new TokenManager(redis, "test-secret");
        String token = manager.issue(alice);

        assertNotNull(token);
        assertEquals(2, token.split("\\.").length, "令牌应为 payload.签名 两段");
        // 写入 Redis 的键前缀正确
        verify(ops).set(org.mockito.ArgumentMatchers.startsWith(RedisKey.loginToken("")), any(), any(Long.class), any());
        assertEquals(alice.getUserId(), manager.resolve(token).getUserId());
    }

    /** 降级路径：Redis 抛异常时，仅凭签名与过期时间仍能还原用户。 */
    @Test
    @SuppressWarnings("unchecked")
    void resolveFallsBackToSignatureWhenRedisDown() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        // 模拟 Redis 不可用
        when(ops.get(anyString())).thenThrow(new RuntimeException("redis down"));

        TokenManager manager = new TokenManager(redis, "test-secret");
        LoginUser bob = new LoginUser(9, "club", "中南大学");
        String token = manager.issue(bob);

        LoginUser resolved = manager.resolve(token);
        assertNotNull(resolved, "Redis 不可用时应降级为签名校验，仍能还原用户");
        assertEquals(9, resolved.getUserId());
        assertEquals("club", resolved.getRole());
    }

    /** 被篡改的令牌验签失败，返回 null。 */
    @Test
    void tamperedTokenRejected() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        TokenManager manager = new TokenManager(redis, "test-secret");
        assertNull(manager.resolve("not-a-valid-token"));
    }

    /** 登出后 Redis 键被删除，解析应为 null（Redis 可用时以 Redis 为准）。 */
    @Test
    @SuppressWarnings("unchecked")
    void removedTokenRejected() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.get(anyString())).thenReturn(null);   // 键已不存在

        TokenManager manager = new TokenManager(redis, "test-secret");
        String token = manager.issue(new LoginUser(1, "admin", "中南大学"));
        assertNull(manager.resolve(token), "Redis 中键不存在即视为已登出");
    }

    /** 续期与删除：应调用 Redis 的 expire 与 delete，且异常被吞掉不抛出。 */
    @Test
    @SuppressWarnings("unchecked")
    void renewAndRemoveSwallowRedisErrors() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        when(redis.expire(anyString(), any(Long.class), any())).thenThrow(new RuntimeException("down"));
        when(redis.delete(anyString())).thenThrow(new RuntimeException("down"));

        TokenManager manager = new TokenManager(redis, "test-secret");
        manager.renew("abc.def");   // 不抛异常即通过
        manager.remove("abc.def");
        verify(redis, times(1)).expire(anyString(), any(Long.class), any());
        verify(redis, times(1)).delete(anyString());
    }
}
