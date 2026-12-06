package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.config.CreditRule;
import com.csu.loop.entity.CreditLog;
import com.csu.loop.entity.User;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.CreditLogMapper;
import com.csu.loop.mapper.UserMapper;
import com.csu.loop.service.CreditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 诚信积分服务实现。
 *
 * <p>积分变动的唯一落库点：先插入 {@code credit_log} 流水，再读当前积分累加写回
 * {@code user.credit_score}，两步在同一事务内，保证流水与汇总一致。</p>
 */
@Service
public class CreditServiceImpl implements CreditService {

    private static final Logger log = LoggerFactory.getLogger(CreditServiceImpl.class);

    /** 初始积分：用户积分字段为空时以此兜底 */
    private static final int DEFAULT_SCORE = 0;

    private final CreditLogMapper creditLogMapper;
    private final UserMapper userMapper;

    public CreditServiceImpl(CreditLogMapper creditLogMapper, UserMapper userMapper) {
        this.creditLogMapper = creditLogMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void change(Integer userId, CreditRule rule, Integer refId, String remark) {
        if (userId == null || rule == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "积分变更参数不完整");
        }

        // 1. 记流水（可追溯）
        CreditLog logEntry = new CreditLog();
        logEntry.setUserId(userId);
        logEntry.setChangeValue(rule.getScore());
        logEntry.setReasonType(rule.getType());
        logEntry.setRefId(refId);
        logEntry.setRemark(remark);
        creditLogMapper.insert(logEntry);

        // 2. 同步汇总值：读当前积分再累加（本方法属唯一写入口，无并发覆盖问题由事务 + 业务单兜底）
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "积分所属用户不存在");
        }
        int current = user.getCreditScore() == null ? DEFAULT_SCORE : user.getCreditScore();
        User patch = new User();
        patch.setId(userId);
        patch.setCreditScore(current + rule.getScore());
        userMapper.updateById(patch);

        log.info("积分变更 userId={} rule={} delta={} refId={}", userId, rule.getType(), rule.getScore(), refId);
    }
}
