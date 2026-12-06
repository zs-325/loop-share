package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.config.RedisKey;
import com.csu.loop.dto.CampusAuthDTO;
import com.csu.loop.entity.User;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.UserMapper;
import com.csu.loop.service.CampusAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 校园身份认证实现：校验「学号 + 校园邮箱验证码」，通过后置 auth_status=1。
 *
 * <p>验证码存于 Redis {@code verify:code:{studentNo}}，5 分钟过期（过期由写入方设置，
 * 本服务只读取比对）。校验成功后更新 user.auth_status 为 1（已认证）。</p>
 */
@Service
public class CampusAuthServiceImpl implements CampusAuthService {

    private static final Logger log = LoggerFactory.getLogger(CampusAuthServiceImpl.class);

    /** 已认证 */
    private static final int AUTH_STATUS_PASS = 1;

    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public CampusAuthServiceImpl(UserMapper userMapper, RedisTemplate<String, Object> redisTemplate) {
        this.userMapper = userMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void campusAuth(CampusAuthDTO dto, Integer userId) {
        if (dto == null || !StringUtils.hasText(dto.getStudentNo()) || !StringUtils.hasText(dto.getCode())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "学号与验证码不能为空");
        }

        String studentNo = dto.getStudentNo().trim();
        String inputCode = dto.getCode().trim();

        // 1. 从 Redis 取验证码比对（无效 / 过期均视为验证码错误）
        Object cached;
        try {
            cached = redisTemplate.opsForValue().get(RedisKey.verifyCode(studentNo));
        } catch (Exception e) {
            log.warn("读取验证码失败（Redis 不可用）studentNo={}", studentNo);
            throw new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE, "验证码服务暂不可用，请稍后重试");
        }
        if (cached == null || !inputCode.equals(String.valueOf(cached))) {
            throw new BizException(ErrorCode.PARAM_ERROR, "验证码错误或已过期");
        }

        // 2. 更新本人认证状态为已认证
        User update = new User();
        update.setId(userId);
        update.setStudentNo(studentNo);
        update.setAuthStatus(AUTH_STATUS_PASS);
        userMapper.updateById(update);

        // 3. 验证码一次性使用，校验后删除
        try {
            redisTemplate.delete(RedisKey.verifyCode(studentNo));
        } catch (Exception e) {
            log.warn("删除验证码失败（Redis 不可用）studentNo={}", studentNo);
        }
        log.info("校园认证通过 userId={} studentNo={}", userId, studentNo);
    }
}
