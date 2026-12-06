package com.csu.loop.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 请求日志拦截器。
 *
 * <p>拦截器（Interceptor）工作在 DispatcherServlet 内部、Controller 之前，
 * 能拿到 HandlerMethod，适合做"跟业务相关"的横切：登录校验、请求计时、日志埋点。</p>
 *
 * <p>与过滤器（Filter）的区别：Filter 更靠外，在 Servlet 容器层面，拿不到
 * Spring 的 Bean 上下文细节；Interceptor 更靠内，能注入 Bean。</p>
 *
 * <p>这里的实现很轻：只记录耗时，用来演示拦截器的注册方式。</p>
 */
@Component
public class LogInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LogInterceptor.class);

    /** 在请求处理前记录起始时间，塞进 request 属性里，postHandle 时再取出来算差值 */
    private static final String START_TIME_ATTR = "requestStartTime";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTR, System.currentTimeMillis());
        // 返回 true 才继续往下走；返回 false 会直接中断请求
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Object start = request.getAttribute(START_TIME_ATTR);
        long cost = (start instanceof Long) ? (System.currentTimeMillis() - (Long) start) : -1;

        log.info("{} {} -> {} ({} ms)",
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                cost);
    }
}
