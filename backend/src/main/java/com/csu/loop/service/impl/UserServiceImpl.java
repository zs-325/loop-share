package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.Role;
import com.csu.loop.dto.LoginDTO;
import com.csu.loop.entity.User;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.UserMapper;
import com.csu.loop.security.LoginUser;
import com.csu.loop.security.TokenManager;
import com.csu.loop.service.UserService;
import com.csu.loop.vo.LoginVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 用户服务实现：登录、退出。
 *
 * <p>密码校验收敛到 {@link #checkPassword} 一个方法，课程环境可直接比对明文、
 * 工程环境换 BCrypt 只改此处；本项目按工程环境用 BCrypt。</p>
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /** 账号状态：停用 */
    private static final int STATUS_DISABLED = 0;

    private final UserMapper userMapper;
    private final TokenManager tokenManager;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserMapper userMapper, TokenManager tokenManager, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.tokenManager = tokenManager;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        // 1. 基础非空校验
        if (dto == null || !StringUtils.hasText(dto.getUsername()) || !StringUtils.hasText(dto.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }

        // 2. 按账号查询（用 selectPage 传条件，命中 uk_username 唯一索引）
        User condition = new User();
        condition.setUsername(dto.getUsername().trim());
        User user = userMapper.selectPage(condition).stream().findFirst().orElse(null);

        // 3. 账号不存在或密码错误：统一返回 1004，不区分具体原因
        if (user == null || !checkPassword(dto.getPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }

        // 4. 停用账号拒绝登录
        if (user.getStatus() != null && user.getStatus() == STATUS_DISABLED) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }

        // 5. 组装登录态并签发令牌
        LoginUser loginUser = new LoginUser(user.getId(), user.getRole(), user.getCampus(), user.getAuthStatus());
        String token = tokenManager.issue(loginUser);
        log.info("用户登录成功 userId={} role={}", user.getId(), user.getRole());

        // 6. 组装返回
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setRole(user.getRole());
        vo.setCampus(user.getCampus());
        vo.setCreditScore(user.getCreditScore());
        vo.setHomePath(Role.homePathOf(user.getRole()));
        return vo;
    }

    @Override
    public void logout(String token) {
        tokenManager.remove(token);
    }

    /**
     * 密码校验：收敛在此处。
     *
     * <p>工程环境用 BCrypt（{@link PasswordEncoder#matches}）；若课程环境要改明文，
     * 只需把方法体换成 {@code raw.equals(encoded)}，其余代码无需改动。</p>
     *
     * @param raw     用户输入的明文密码
     * @param encoded 库中存储的密码（BCrypt 密文）
     * @return 是否匹配
     */
    private boolean checkPassword(String raw, String encoded) {
        return StringUtils.hasText(encoded) && passwordEncoder.matches(raw, encoded);
    }
}
