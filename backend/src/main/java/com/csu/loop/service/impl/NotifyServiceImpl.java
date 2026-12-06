package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.entity.Notify;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.NotifyMapper;
import com.csu.loop.service.NotifyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 站内通知服务实现：把消息写入 {@code notify} 表，初始未读。
 */
@Service
public class NotifyServiceImpl implements NotifyService {

    private static final Logger log = LoggerFactory.getLogger(NotifyServiceImpl.class);

    /** 未读 */
    private static final int UNREAD = 0;

    private final NotifyMapper notifyMapper;

    public NotifyServiceImpl(NotifyMapper notifyMapper) {
        this.notifyMapper = notifyMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void send(Integer userId, String title, String content, String notifyType) {
        if (userId == null || title == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "通知接收人与标题不能为空");
        }
        Notify notify = new Notify();
        notify.setUserId(userId);
        notify.setTitle(title);
        notify.setContent(content);
        notify.setNotifyType(notifyType);
        notify.setIsRead(UNREAD);
        notifyMapper.insert(notify);
        log.info("站内通知已发送 userId={} type={} title={}", userId, notifyType, title);
    }
}
