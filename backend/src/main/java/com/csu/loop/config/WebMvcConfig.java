package com.csu.loop.config;

import com.csu.loop.interceptor.LogInterceptor;
import com.csu.loop.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Spring MVC 配置。
 *
 * <p>实现 {@link WebMvcConfigurer} 接口（而不是继承已过时的
 * {@code WebMvcConfigurationSupport}），这样不会覆盖 Spring Boot 的自动配置。</p>
 *
 * <p>拦截器执行顺序按注册顺序：先记耗时（LogInterceptor），再做登录与角色校验
 * （LoginInterceptor）。</p>
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final LogInterceptor logInterceptor;
    private final LoginInterceptor loginInterceptor;

    /** 上传根目录，与 FileServiceImpl 使用同一配置项 */
    @Value("${app.upload.root:./upload}")
    private String uploadRoot;

    public WebMvcConfig(LogInterceptor logInterceptor, LoginInterceptor loginInterceptor) {
        this.logInterceptor = logInterceptor;
        this.loginInterceptor = loginInterceptor;
    }

    /**
     * 注册拦截器并指定生效范围。
     *
     * <p>排除路径里的 {@code /error} 是 Spring Boot 的错误转发地址，
     * 不排掉的话异常时会产生一次多余的拦截日志。</p>
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 访问日志：只记耗时，排除探活与错误页
        registry.addInterceptor(logInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/health", "/error");

        // 登录与权限：作用于全部 API；白名单已在 LoginInterceptor 内部判断，
        // 这样未登录的非法路径也能返回统一 JSON，而不是 404 页面
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/**");
    }

    /**
     * 静态资源映射：把上传目录暴露到 /upload/**，供前端直接用相对路径访问。
     *
     * <p>数据库只存相对路径，前端拿到 {@code /upload/202612/xxx.png} 后，
     * 拼上部署域名即可访问；开发阶段直连后端 8080 也能取到图。</p>
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadRoot).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/upload/**")
                .addResourceLocations(location);
    }
}
