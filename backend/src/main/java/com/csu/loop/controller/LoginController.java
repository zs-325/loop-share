package com.csu.loop.controller;

import com.csu.loop.common.Result;
import com.csu.loop.dto.CampusAuthDTO;
import com.csu.loop.dto.LoginDTO;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.security.TokenAuthFilter;
import com.csu.loop.service.CampusAuthService;
import com.csu.loop.service.UserService;
import com.csu.loop.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录与权限入口：登录、退出、校园认证。
 *
 * <p>只做参数转发与登录用户提取，业务在 Service。</p>
 */
@RestController
@RequestMapping("/api")
public class LoginController {

    private final UserService userService;
    private final CampusAuthService campusAuthService;

    public LoginController(UserService userService, CampusAuthService campusAuthService) {
        this.userService = userService;
        this.campusAuthService = campusAuthService;
    }

    /**
     * POST /api/login：校验账号密码并签发令牌。
     *
     * @return 令牌、userId、role、campus、creditScore 与首页地址
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    /**
     * GET /api/logout：删除当前令牌。
     *
     * <p>令牌由 TokenAuthFilter 认证通过后写入请求属性，此处取出后删除。</p>
     */
    @GetMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute(TokenAuthFilter.TOKEN_ATTR);
        if (token instanceof String tokenStr) {
            userService.logout(tokenStr);
        }
        return Result.ok();
    }

    /**
     * POST /api/auth/campus：校验「学号 + 校园邮箱验证码」，通过后置 auth_status=1。
     *
     * <p>认证的是当前登录用户，userId 从登录态取，不接受前端传入。</p>
     */
    @PostMapping("/auth/campus")
    public Result<Void> campusAuth(@RequestBody CampusAuthDTO dto) {
        campusAuthService.campusAuth(dto, PermissionUtil.currentUserId());
        return Result.ok();
    }
}
