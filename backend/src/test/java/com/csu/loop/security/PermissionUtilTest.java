package com.csu.loop.security;

import com.csu.loop.exception.BizException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 认证状态判定测试：未认证用户访问写操作应抛 1006。
 *
 * <p>对应验收「未认证账号发布物品被拒并提示 1006」——发布接口尚未落地，
 * 这里直接验证发布前会调用的 {@link PermissionUtil#requireAuthenticated()}。</p>
 */
class PermissionUtilTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    /** 用一个登录用户填充 SecurityContext。 */
    private void login(Integer userId, String role, Integer authStatus) {
        LoginUser user = new LoginUser(userId, role, "中南大学", authStatus);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    /** 未认证（auth_status=0）→ 抛 1006。 */
    @Test
    void unauthenticatedThrows1006() {
        login(4, "student", 0);
        BizException e = assertThrows(BizException.class, PermissionUtil::requireAuthenticated);
        assertEquals(1006, e.getCode());
    }

    /** 已认证（auth_status=1）→ 通过，不抛异常。 */
    @Test
    void authenticatedPasses() {
        login(4, "student", 1);
        PermissionUtil.requireAuthenticated();
    }

    /** 未登录 → 抛 1002（未登录优先于未认证）。 */
    @Test
    void notLoginThrows1002() {
        BizException e = assertThrows(BizException.class, PermissionUtil::requireAuthenticated);
        assertEquals(1002, e.getCode());
    }
}
