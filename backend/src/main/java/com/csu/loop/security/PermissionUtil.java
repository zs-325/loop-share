package com.csu.loop.security;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.exception.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;

/**
 * 权限与归属判定工具。
 *
 * <p>所有「角色是否足够」「资源是不是本人的」判断都收敛到这里，供拦截器、
 * Service 与切面调用；业务代码里不再散落 if 判断，也便于单测。</p>
 *
 * <p>约定：校验失败统一抛 {@link BizException}，由全局异常处理器转成 JSON。</p>
 */
public final class PermissionUtil {

    private PermissionUtil() {
    }

    /* ==================== 当前登录用户 ==================== */

    /** 当前是否已登录。 */
    public static boolean isLogin() {
        return currentUser() != null;
    }

    /** 取当前登录用户；未登录返回 null。 */
    public static LoginUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        Object principal = auth.getPrincipal();
        return (principal instanceof LoginUser loginUser) ? loginUser : null;
    }

    /** 取当前登录用户，未登录直接抛 1002。 */
    public static LoginUser requireLogin() {
        LoginUser user = currentUser();
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    /** 当前登录用户 id，未登录抛 1002。 */
    public static Integer currentUserId() {
        return requireLogin().getUserId();
    }

    /** 当前登录用户角色，未登录抛 1002。 */
    public static String currentRole() {
        return requireLogin().getRole();
    }

    /* ==================== 角色判定 ==================== */

    /**
     * 校验当前用户是否具备指定角色之一。
     *
     * @param roles 允许的角色（admin / club / student）
     * @throws BizException 未登录抛 1002；角色不符抛 1003
     */
    public static void checkRole(String... roles) {
        LoginUser user = requireLogin();
        if (roles == null || roles.length == 0) {
            return;
        }
        boolean match = Arrays.stream(roles).anyMatch(r -> r.equals(user.getRole()));
        if (!match) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 判断给定用户是否具备指定角色之一（不抛异常，供拦截器做分支判断）。
     *
     * @param user  登录用户
     * @param roles 允许的角色
     * @return 用户非空且角色命中任一即返回 true；roles 为空视为不限制，返回 true
     */
    public static boolean hasRole(LoginUser user, String... roles) {
        if (user == null) {
            return false;
        }
        if (roles == null || roles.length == 0) {
            return true;
        }
        return Arrays.stream(roles).anyMatch(r -> r.equals(user.getRole()));
    }

    /* ==================== 认证状态判定 ==================== */

    /**
     * 校验当前用户已完成校园身份认证。
     *
     * <p>用于「未认证用户可浏览但不可发布」：发布、发起流转等写操作前调用，
     * 未认证抛 {@link ErrorCode#NOT_AUTHENTICATED}（1006）。</p>
     *
     * @throws BizException 未登录抛 1002；未认证抛 1006
     */
    public static void requireAuthenticated() {
        LoginUser user = requireLogin();
        if (!Integer.valueOf(1).equals(user.getAuthStatus())) {
            throw new BizException(ErrorCode.NOT_AUTHENTICATED);
        }
    }

    /* ==================== 归属判定 ==================== */

    /**
     * 校验资源是否属于当前用户（如「只能编辑自己的物品」）。
     *
     * @param ownerId 资源归属人 id
     * @throws BizException 未登录抛 1002；不是本人抛 1003
     */
    public static void checkOwner(Integer ownerId) {
        LoginUser user = requireLogin();
        if (ownerId == null || !ownerId.equals(user.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 校验当前用户是否为单据的双方之一（如流转单的发起方或接收方）。
     *
     * @param userIds 允许访问该资源的用户 id 集合
     * @throws BizException 未登录抛 1002；不在其中抛 1003
     */
    public static void checkParty(Integer... userIds) {
        LoginUser user = requireLogin();
        if (userIds == null || Arrays.stream(userIds).noneMatch(id -> id != null && id.equals(user.getUserId()))) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }
}
