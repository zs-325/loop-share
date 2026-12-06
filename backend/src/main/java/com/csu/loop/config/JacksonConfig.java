package com.csu.loop.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 序列化配置：统一前后端 JSON 的"长相"。
 *
 * <p>解决两个常见坑：</p>
 * <ol>
 *   <li><b>Long 精度丢失</b>：JavaScript 的 Number 只有 53 位有效精度，
 *       雪花算法生成的 19 位主键直接返回会被截断（末位变 0）。
 *       所以把 Long / long 一律序列化成字符串。</li>
 *   <li><b>Java 8 时间格式</b>：默认会序列化成数组或时间戳，前端不好用，
 *       这里统一成 {@code yyyy-MM-dd HH:mm:ss}。</li>
 * </ol>
 */
@Configuration
public class JacksonConfig {

    /** 日期时间格式，前后端保持一致 */
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    /** 纯日期格式 */
    private static final String DATE_PATTERN = "yyyy-MM-dd";

    /**
     * 用 {@link Jackson2ObjectMapperBuilderCustomizer} 定制 Spring Boot 自动配置的
     * ObjectMapper，而不是自己 new 一个。这样 Security 组件里注入的 ObjectMapper
     * 也走同一套规则，不会出现"Controller 和异常处理输出格式不一致"的问题。
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            // 用 modulesToInstall（追加）而不是 modules（覆盖），
            // 这样 Spring Boot 默认注册的模块（如 ParameterNamesModule）不会被顶掉
            builder.modulesToInstall(javaTimeModule(), longToStringModule());
            // 值为 null 的字段不参与序列化，响应体更精简
            builder.serializationInclusion(JsonInclude.Include.NON_NULL);
        };
    }

    /** Java 8 时间类型的序列化 / 反序列化规则 */
    private JavaTimeModule javaTimeModule() {
        JavaTimeModule module = new JavaTimeModule();
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(DATE_PATTERN);

        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dateTimeFormatter));
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(dateTimeFormatter));
        module.addSerializer(LocalDate.class, new LocalDateSerializer(dateFormatter));
        module.addDeserializer(LocalDate.class, new LocalDateDeserializer(dateFormatter));
        return module;
    }

    /** Long 统统转成字符串，规避前端精度丢失 */
    private SimpleModule longToStringModule() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        // Long.TYPE 是基本类型 long，包装类型和基本类型要分别注册，否则漏一个
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        return module;
    }
}
