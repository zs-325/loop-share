package com.csu.loop.service;

import com.csu.loop.dto.CampusAuthDTO;

/**
 * 校园身份认证服务：校验「学号 + 校园邮箱验证码」，通过后置 auth_status=1。
 *
 * <p>验证码存于 Redis 键 {@code verify:code:{studentNo}}，5 分钟过期。
 * 本服务只负责<b>校验</b>；验证码的生成与下发（发邮件）由后续的发送接口负责。</p>
 */
public interface CampusAuthService {

    /**
     * 校验验证码并把当前用户置为已认证。
     *
     * @param dto    学号与验证码
     * @param userId 当前登录用户 id（认证的是本人）
     */
    void campusAuth(CampusAuthDTO dto, Integer userId);
}
