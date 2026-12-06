package com.csu.loop.security;

import com.csu.loop.config.RedisKey;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 登录令牌管理器：签发、查询、续期、删除。
 *
 * <p><b>令牌格式</b>（方案 A，自带签名载荷）：</p>
 * <pre>
 *   base64url(payloadJson) + "." + base64url(HMAC-SHA256(payloadJson, secret))
 *   payloadJson = {"u":userId,"r":role,"c":campus,"e":过期毫秒,"j":随机UUID}
 * </pre>
 *
 * <p><b>为什么不是裸 UUID</b>：需求要求「Redis 不可用时降级为无状态签名校验」。
 * 裸 UUID 不含任何用户信息，脱离 Redis 无法还原登录态，也就无从校验。
 * 因此令牌内嵌经 HMAC 签名的用户信息，从而既能走 Redis（支持主动踢下线与滑动续期），
 * 又能在 Redis 故障时仅凭签名与过期时间还原登录用户。</p>
 *
 * <p><b>双通道</b>：</p>
 * <ol>
 *   <li>正常：令牌写入 Redis {@code login:token:{token}}，值为 LoginUser 的 JSON，
 *       有效期 30 分钟；查询以 Redis 为准，键不存在即视为已失效（支持登出删除）。</li>
 *   <li>降级：Redis 抛异常时，改为校验签名与过期时间，还原登录用户，接口不返回 500。</li>
 * </ol>
 */
@Component
public class TokenManager {

    private static final Logger log = LoggerFactory.getLogger(TokenManager.class);

    /** 令牌有效期：30 分钟 */
    private static final long TTL_MINUTES = 30L;

    /** HMAC 算法 */
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final RedisTemplate<String, Object> redisTemplate;
    private final byte[] secret;

    /**
     * 令牌载荷专用 ObjectMapper，<b>不复用 Web 层的 ObjectMapper</b>：
     * 后者被 JacksonConfig 配置成「Long 一律序列化成字符串」，会把过期时间写成字符串，
     * 导致令牌格式随 Web 配置漂移。这里用独立实例，保证令牌格式稳定、自包含。
     */
    private static final ObjectMapper TOKEN_MAPPER = new ObjectMapper();

    public TokenManager(RedisTemplate<String, Object> redisTemplate,
                        @Value("${app.token.secret}") String secret) {
        this.redisTemplate = redisTemplate;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /* ==================== 签发 ==================== */

    /**
     * 为登录用户签发令牌，并写入 Redis（30 分钟过期）。
     *
     * @param user 登录用户
     * @return 令牌串
     */
    public String issue(LoginUser user) {
        long expireAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(TTL_MINUTES);
        String token = buildToken(user, expireAt);
        // Redis 写失败不影响本次登录：令牌本身自带签名，仍可在降级通道使用
        try {
            redisTemplate.opsForValue().set(RedisKey.loginToken(token), user, TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("令牌写 Redis 失败，降级为无状态模式 token 前缀={}", brief(token), e);
        }
        return token;
    }

    /* ==================== 查询 ==================== */

    /**
     * 解析令牌并还原登录用户。
     *
     * @param token 令牌串
     * @return 登录用户；令牌无效、被删除或已过期时返回 null
     */
    public LoginUser resolve(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        // 先验签名与过期时间：不依赖任何 IO，是降级通道的基础
        LoginUser payloadUser = verifyAndParse(token);
        if (payloadUser == null) {
            return null;
        }
        try {
            Object cached = redisTemplate.opsForValue().get(RedisKey.loginToken(token));
            if (cached == null) {
                // Redis 可用但键不存在：说明已登出或被清理，按失效处理（保证登出即时生效）
                return null;
            }
            return TOKEN_MAPPER.convertValue(cached, LoginUser.class);
        } catch (Exception e) {
            // Redis 不可用：降级为无状态签名校验，直接信任已验签的载荷
            log.warn("Redis 不可用，令牌校验降级为签名校验 token 前缀={}", brief(token));
            return payloadUser;
        }
    }

    /* ==================== 续期 ==================== */

    /**
     * 续期：每次访问成功后重置 30 分钟过期。
     *
     * <p>降级（Redis 不可用）时静默跳过，不抛异常。</p>
     *
     * @param token 令牌串
     */
    public void renew(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        try {
            redisTemplate.expire(RedisKey.loginToken(token), TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("令牌续期失败（Redis 不可用），忽略 token 前缀={}", brief(token));
        }
    }

    /* ==================== 删除（登出） ==================== */

    /**
     * 删除令牌（登出）。
     *
     * @param token 令牌串
     */
    public void remove(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        try {
            redisTemplate.delete(RedisKey.loginToken(token));
        } catch (Exception e) {
            log.warn("令牌删除失败（Redis 不可用），忽略 token 前缀={}", brief(token));
        }
    }

    /* ==================== 内部实现 ==================== */

    /** 组装令牌：payload + "." + 签名。 */
    private String buildToken(LoginUser user, long expireAt) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("u", user.getUserId());
        payload.put("r", user.getRole());
        payload.put("c", user.getCampus());
        payload.put("a", user.getAuthStatus());
        payload.put("e", expireAt);
        payload.put("j", UUID.randomUUID().toString());
        String payloadJson;
        try {
            payloadJson = TOKEN_MAPPER.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("令牌载荷序列化失败", e);
        }
        String body = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        return body + "." + sign(body);
    }

    /** 验签 + 解析 + 过期判断；任一步失败返回 null。 */
    private LoginUser verifyAndParse(String token) {
        int dot = token.lastIndexOf('.');
        if (dot <= 0 || dot == token.length() - 1) {
            return null;
        }
        String body = token.substring(0, dot);
        String signature = token.substring(dot + 1);
        if (!MessageDigest.isEqual(sign(body).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            String json = new String(Base64.getUrlDecoder().decode(body), StandardCharsets.UTF_8);
            Map<?, ?> payload = TOKEN_MAPPER.readValue(json, Map.class);
            Object exp = payload.get("e");
            if (exp == null || System.currentTimeMillis() > ((Number) exp).longValue()) {
                return null;
            }
            Integer userId = payload.get("u") == null ? null : ((Number) payload.get("u")).intValue();
            String role = (String) payload.get("r");
            String campus = (String) payload.get("c");
            Integer authStatus = payload.get("a") == null ? null : ((Number) payload.get("a")).intValue();
            if (userId == null || role == null) {
                return null;
            }
            return new LoginUser(userId, role, campus, authStatus);
        } catch (Exception e) {
            return null;
        }
    }

    /** 对载荷做 HMAC-SHA256，返回 base64url 串。 */
    private String sign(String body) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            byte[] raw = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    /** 日志里只留令牌前缀，避免整串令牌进日志 */
    private String brief(String token) {
        return token.length() <= 8 ? token : token.substring(0, 8) + "...";
    }
}
