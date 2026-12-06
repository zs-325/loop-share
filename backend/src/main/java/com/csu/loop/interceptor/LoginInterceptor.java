package com.csu.loop.interceptor;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.Result;
import com.csu.loop.security.LoginUser;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.security.RequireRole;
import com.csu.loop.security.TokenAuthFilter;
import com.csu.loop.security.TokenManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：白名单放行 + 未登录拦截 + 角色校验 + 令牌续期。
 *
 * <p>位于 Spring Security 过滤器链之后、Controller 之前。过滤器只负责「认证」，
 * 本拦截器负责按路径白名单和 {@link RequireRole} 注解做「授权」：</p>
 * <ol>
 *   <li>路径命中白名单 → 直接放行（不要求登录）；</li>
 *   <li>未命中白名单且未登录 → 返回 {@code {code:1002}} 的 JSON；</li>
 *   <li>已登录 → 若方法/类上有 {@link RequireRole}，调用 {@link PermissionUtil#checkRole}
 *       校验角色，不符返回 {@code {code:1003}}；</li>
 *   <li>校验通过 → 调 {@link TokenManager#renew} 滑动续期 30 分钟。</li>
 * </ol>
 *
 * <p>角色名不写死在这里，统一由注解传入 {@code PermissionUtil} 判定。</p>
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    /** 存令牌的请求属性名，由 TokenAuthFilter 写入，供此处续期使用 */
    public static final String TOKEN_ATTR = TokenAuthFilter.TOKEN_ATTR;

    /**
     * 免登录白名单（Ant 风格）。与《详细设计》三（三）一致，
     * 另加 /api/health 探活与静态资源。
     */
    private static final String[] WHITE_LIST = {
            "/api/login",
            "/api/auth/campus",
            "/api/item/search",
            "/api/item/detail",
            "/api/dict/**",
            "/api/skill/list",
            "/api/activity/list",
            "/api/activity/detail",
            "/api/review/list",
            "/api/health",
            // 静态资源：前端构建产物、上传文件访问等
            "/static/**", "/favicon.ico", "/css/**", "/js/**", "/images/**", "/upload/**", "/error"
    };

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private final TokenManager tokenManager;
    private final ObjectMapper objectMapper;

    public LoginInterceptor(TokenManager tokenManager, ObjectMapper objectMapper) {
        this.tokenManager = tokenManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request,
                             @NonNull HttpServletResponse response,
                             @NonNull Object handler) throws Exception {
        // CORS 预检请求交给 Spring Security 的 CORS 处理，拦截器直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        // 白名单直接放行
        if (isWhiteList(path)) {
            return true;
        }

        // 非白名单：要求已登录
        LoginUser user = PermissionUtil.currentUser();
        if (user == null) {
            writeJson(response, ErrorCode.UNAUTHORIZED);
            return false;
        }

        // 角色校验（注解声明，PermissionUtil 判定）
        if (handler instanceof HandlerMethod handlerMethod) {
            RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
            }
            if (requireRole != null && !PermissionUtil.hasRole(user, requireRole.value())) {
                writeJson(response, ErrorCode.FORBIDDEN);
                return false;
            }
        }

        // 校验通过：滑动续期
        Object token = request.getAttribute(TOKEN_ATTR);
        if (token instanceof String tokenStr) {
            tokenManager.renew(tokenStr);
        }
        return true;
    }

    /** 路径是否命中白名单。 */
    private boolean isWhiteList(String path) {
        for (String pattern : WHITE_LIST) {
            if (MATCHER.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    /** 写统一 JSON 响应，HTTP 状态保持 200，业务成败看 code。 */
    private void writeJson(HttpServletResponse response, int code) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code)));
    }
}
