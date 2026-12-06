/**
 * 配置层。
 *
 * <p>集中放 @Configuration 类，每个类只负责一块关注点：</p>
 * <ul>
 *   <li>SecurityConfig —— 认证授权规则、密码编码器、跨域；</li>
 *   <li>RedisConfig —— RedisTemplate 的序列化方式；</li>
 *   <li>JacksonConfig —— 日期格式、Long 转 String；</li>
 *   <li>WebMvcConfig —— 拦截器、静态资源、消息转换器。</li>
 * </ul>
 *
 * <p>约定：能用 application.yml 表达的就不要写 Java 配置类，
 * 这里只放 yml 表达不了的（比如要写 Lambda、要注册多个 Bean）。</p>
 */
package com.csu.loop.config;
