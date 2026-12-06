package com.csu.loop.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明接口所需的角色。
 *
 * <p>标注在 Controller 方法（或类）上，由 {@link com.csu.loop.interceptor.LoginInterceptor}
 * 在进入 Controller 前读取并交给 {@link PermissionUtil#checkRole} 判定，
 * 不通过则抛出 {@code BizException(1003)}。</p>
 *
 * <p>这样角色要求只写在注解里，拦截器本身不硬编码任何角色名，
 * 满足「权限判断调用 PermissionUtil，不写死在拦截器里」的约定。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** 允许访问的角色，满足其中之一即可（admin / club / student）。 */
    String[] value();
}
