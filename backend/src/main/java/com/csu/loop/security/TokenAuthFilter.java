package com.csu.loop.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 令牌认证过滤器。
 *
 * <p>从请求头 {@code Authorization} 解析令牌（支持 {@code Bearer xxx} 与裸令牌两种写法），
 * 交给 {@link TokenManager} 还原登录用户，成功则写入 {@code SecurityContext}；
 * 令牌缺失或无效时<b>不在此处拒绝</b>（SecurityContext 置空即可），
 * 由 {@link com.csu.loop.interceptor.LoginInterceptor} 按白名单统一决定放行或返回 1002。</p>
 *
 * <p>注册在 Spring Security 过滤器链中（见 SecurityConfig），只负责「认证」，不负责「授权」。</p>
 */
@Component
public class TokenAuthFilter extends OncePerRequestFilter {

    /** 请求头名 */
    private static final String AUTH_HEADER = "Authorization";

    /** Bearer 前缀 */
    private static final String BEARER_PREFIX = "Bearer ";

    /** 存令牌的请求属性名，认证通过后写入，供拦截器续期时读取 */
    public static final String TOKEN_ATTR = "loginToken";

    /** 角色 -> Spring Security 权限名的前缀，便于 @PreAuthorize 使用 */
    private static final String ROLE_PREFIX = "ROLE_";

    private final TokenManager tokenManager;

    public TokenAuthFilter(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);
        if (StringUtils.hasText(token)) {
            LoginUser user = tokenManager.resolve(token);
            if (user != null) {
                // 认证通过：写入 SecurityContext，并把令牌塞进请求属性供拦截器续期使用
                var authorities = List.of(new SimpleGrantedAuthority(ROLE_PREFIX + user.getRole()));
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
                request.setAttribute(TOKEN_ATTR, token);
            }
        }
        filterChain.doFilter(request, response);
    }

    /** 取令牌：优先 Authorization 头，兼容 Bearer 前缀；不在 URL 中取令牌。 */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(AUTH_HEADER);
        if (!StringUtils.hasText(header)) {
            return null;
        }
        return header.startsWith(BEARER_PREFIX) ? header.substring(BEARER_PREFIX.length()).trim() : header.trim();
    }
}
