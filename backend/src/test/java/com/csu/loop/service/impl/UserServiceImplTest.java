package com.csu.loop.service.impl;

import com.csu.loop.dto.LoginDTO;
import com.csu.loop.entity.User;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.UserMapper;
import com.csu.loop.security.TokenManager;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * UserServiceImpl 登录分支单元测试：覆盖停用账号（1005）与密码错误（1004）。
 *
 * <p>用 mock 的 UserMapper + 真实 BCrypt 编码器，不依赖数据库，
 * 专门补上端到端用例覆盖不到的「账号已停用」分支。</p>
 */
class UserServiceImplTest {

    private final UserMapper userMapper = mock(UserMapper.class);
    private final TokenManager tokenManager = mock(TokenManager.class);
    private final UserServiceImpl service =
            new UserServiceImpl(userMapper, tokenManager, new BCryptPasswordEncoder());

    /** 停用账号（status=0）→ 抛 1005。 */
    @Test
    void disabledAccountThrows1005() {
        User u = new User();
        u.setId(9);
        u.setUsername("frozen");
        u.setPassword(new BCryptPasswordEncoder().encode("123456"));
        u.setRole("student");
        u.setStatus(0);
        when(userMapper.selectPage(any())).thenReturn(List.of(u));

        BizException e = assertThrows(BizException.class, () -> service.login(dto("frozen", "123456")));
        assertEquals(1005, e.getCode());
    }

    /** 密码错误 → 抛 1004。 */
    @Test
    void wrongPasswordThrows1004() {
        User u = new User();
        u.setId(4);
        u.setUsername("student01");
        u.setPassword(new BCryptPasswordEncoder().encode("123456"));
        u.setRole("student");
        u.setStatus(1);
        when(userMapper.selectPage(any())).thenReturn(List.of(u));

        BizException e = assertThrows(BizException.class, () -> service.login(dto("student01", "bad")));
        assertEquals(1004, e.getCode());
    }

    /** 账号不存在 → 同样 1004，不区分。 */
    @Test
    void unknownUserThrows1004() {
        when(userMapper.selectPage(any())).thenReturn(List.of());
        BizException e = assertThrows(BizException.class, () -> service.login(dto("ghost", "123456")));
        assertEquals(1004, e.getCode());
    }

    private LoginDTO dto(String username, String password) {
        LoginDTO dto = new LoginDTO();
        dto.setUsername(username);
        dto.setPassword(password);
        return dto;
    }
}
