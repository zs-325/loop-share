package com.csu.loop.service;

import com.csu.loop.dto.LoginDTO;
import com.csu.loop.vo.LoginVO;

/**
 * 用户服务：账号校验、登录态组装、退出登录。
 */
public interface UserService {

    /**
     * 登录：校验账号密码，签发令牌，组装首页地址。
     *
     * @param dto 账号密码
     * @return 登录结果（令牌、用户摘要、首页地址）
     */
    LoginVO login(LoginDTO dto);

    /**
     * 退出登录：删除当前令牌。
     *
     * @param token 令牌串
     */
    void logout(String token);
}
