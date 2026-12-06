package com.csu.loop.service;

import com.csu.loop.config.CreditRule;

/**
 * 诚信积分服务：积分变动的<b>唯一入口</b>。
 *
 * <p>业务代码（如流转单完成）需要给对方加分时，<b>必须调用本服务</b>，
 * 不得直接读写 {@code user.credit_score}：本服务负责在一条事务内同时写入
 * {@code credit_log} 流水（可追溯）与更新 {@code user.credit_score} 汇总值，
 * 保证两者一致。</p>
 */
public interface CreditService {

    /**
     * 变更某用户诚信积分：按规则取分值，写一条积分流水并同步更新用户积分汇总。
     *
     * <p>同一事务内、幂等由调用方保证（如流转单完成有状态机兜底，不会重复加分）。</p>
     *
     * @param userId 用户 id
     * @param rule   积分规则（决定分值，见 {@link CreditRule}）
     * @param refId  关联业务单号（如流转单 id），可空
     * @param remark 变动说明，可空
     */
    void change(Integer userId, CreditRule rule, Integer refId, String remark);
}
