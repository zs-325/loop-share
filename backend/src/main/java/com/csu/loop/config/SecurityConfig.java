package com.csu.loop.config;

import com.csu.loop.security.RestAccessDeniedHandler;
import com.csu.loop.security.RestAuthenticationEntryPoint;
import com.csu.loop.security.TokenAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 配置。
 *
 * <p>本项目的鉴权分工：<b>过滤器链只负责「认证」与放行，授权交给 LoginInterceptor</b>。</p>
 * <ul>
 *   <li>关闭 CSRF、关闭默认登录页 / HTTP Basic / Logout，采用无状态会话；</li>
 *   <li>{@link TokenAuthFilter} 插在用户名密码过滤器之前，从请求头解析令牌并写入 SecurityContext；</li>
 *   <li>过滤器链对所有请求放行（permitAll），未登录的拦截统一由
 *       {@code LoginInterceptor} 按白名单返回 code=1002，保证响应体格式一致；</li>
 *   <li>注册 CORS：只放行前端域名与必要请求头。</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
// 开启方法级权限：后续可在 Service 上写 @PreAuthorize("hasRole('ADMIN')")
@EnableMethodSecurity
public class SecurityConfig {

    private final TokenAuthFilter tokenAuthFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    /** 允许跨域的前端域名，逗号分隔；默认放行 Vite 常见地址，可用配置覆盖 */
    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String allowedOrigins;

    public SecurityConfig(TokenAuthFilter tokenAuthFilter,
                          RestAuthenticationEntryPoint authenticationEntryPoint,
                          RestAccessDeniedHandler accessDeniedHandler) {
        this.tokenAuthFilter = tokenAuthFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    /**
     * 安全过滤器链：Spring Security 6 起统一用 Lambda DSL，链式写法已废弃。
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 启用 CORS，具体规则见下面的 corsConfigurationSource()
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // 无状态服务不需要 CSRF Token
                .csrf(csrf -> csrf.disable())
                // 不用 Session 保存登录态，令牌方案天然无状态
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 默认的登录页、HTTP Basic 弹窗、Logout 都不需要
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                // 未登录 / 无权限时返回 JSON，而不是重定向到登录页
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)   // 401
                        .accessDeniedHandler(accessDeniedHandler)             // 403
                )
                // 令牌过滤器：在用户名密码过滤器之前解析令牌、写入 SecurityContext
                .addFilterBefore(tokenAuthFilter, UsernamePasswordAuthenticationFilter.class)
                // 过滤器链只做认证与放行；是否允许访问由 LoginInterceptor 按白名单决定
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * 密码编码器：BCrypt 自带随机盐，同一明文每次加密结果都不同，
     * 比 MD5 加盐更安全。注册时 encode，登录时 matches。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 跨域配置：只放行前端域名与 Authorization、Content-Type 请求头。
     * 不用通配 *，生产环境把 allowedOrigins 收窄成真实域名即可。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 用 OriginPattern 而不是 Origin，才能配合 allowCredentials=true 使用
        config.setAllowedOriginPatterns(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        // 只放行必要请求头：Authorization 携带令牌，Content-Type 用于 JSON / 表单
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);
        // 让浏览器能读到自定义的响应头（如后续放 Token 的 Authorization）
        config.setExposedHeaders(List.of("Authorization"));
        config.setMaxAge(3600L);    // 预检结果缓存 1 小时，减少 OPTIONS 请求

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
