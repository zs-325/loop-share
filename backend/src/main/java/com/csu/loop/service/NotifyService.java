package com.csu.loop.service;

/**
 * 站内通知服务：向用户推送站内消息。
 *
 * <p>技能邀约等场景通过本服务把消息落到 {@code notify} 表，避免业务代码直接拼装
 * 通知实体、散落写库逻辑。</p>
 */
public interface NotifyService {

    /** 消息类型：流转相关（订单、邀约）。 */
    String TYPE_ORDER = "order";

    /**
     * 发送一条站内通知（未读）。
     *
     * @param userId     接收人 id
     * @param title      通知标题
     * @param content    通知正文
     * @param notifyType 消息类型（order / audit / credit / system）
     */
    void send(Integer userId, String title, String content, String notifyType);
}
