package com.csu.loop.config;

/**
 * Redis 键模板集中定义。
 *
 * <p>所有 Redis 键都必须经本类生成，<b>禁止在业务代码里手写键名字符串</b>，
 * 避免同一处键在不同类里拼写出入导致读写错位。新增模块时在这里追加对应模板即可。</p>
 *
 * <p>{@link #loginToken(String)} 是本项目登录态使用的键；后续模块（标签权重、
 * 热门榜、活动名额、看板缓存）落地时在此补充。</p>
 */
public final class RedisKey {

    /** 工具类，禁止实例化 */
    private RedisKey() {
    }

    /** 登录令牌键前缀，最终形如 {@code login:token:{token}} */
    private static final String LOGIN_TOKEN_PREFIX = "login:token:";

    /** 校园认证验证码键前缀，最终形如 {@code verify:code:{studentNo}} */
    private static final String VERIFY_CODE_PREFIX = "verify:code:";

    /**
     * 登录令牌键。
     *
     * @param token 令牌串
     * @return {@code login:token:{token}}
     */
    public static String loginToken(String token) {
        return LOGIN_TOKEN_PREFIX + token;
    }

    /**
     * 校园认证验证码键。
     *
     * @param studentNo 学号
     * @return {@code verify:code:{studentNo}}
     */
    public static String verifyCode(String studentNo) {
        return VERIFY_CODE_PREFIX + studentNo;
    }
}
