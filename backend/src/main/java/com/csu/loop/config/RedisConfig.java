package com.csu.loop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置。
 *
 * <p>Spring Boot 默认提供的 {@code RedisTemplate<Object,Object>} 用 JDK 序列化，
 * 存进 Redis 的内容是二进制乱码，用 redis-cli 根本看不懂。这里换成
 * <b>key 用字符串、value 用 JSON</b>，可读性和跨语言兼容性都更好。</p>
 *
 * <p>连接信息（host/port/password）不写在这里，而是按环境放在
 * application-dev.yml / application-prod.yml 里。</p>
 */
@Configuration
public class RedisConfig {

    /**
     * 通用 RedisTemplate：适合缓存对象、验证码、计数器等。
     *
     * @param factory Spring Boot 根据配置自动创建的连接工厂（默认 Lettuce）
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // key 用纯字符串，方便在 redis-cli 里按 key 排查问题
        StringRedisSerializer keySerializer = new StringRedisSerializer();
        // value 用 JSON，存进去的对象在 redis-cli 里能直接看懂
        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer();

        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);

        // 让上面的序列化器生效，否则 set/get 时拿到的是默认配置
        template.afterPropertiesSet();
        return template;
    }
}
