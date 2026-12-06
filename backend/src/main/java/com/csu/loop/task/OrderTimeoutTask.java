package com.csu.loop.task;

import com.csu.loop.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 流转单超时关单定时任务。
 *
 * <p>周期扫描「待确认」且已超过约定时长的流转单，自动取消并解锁物品，
 * 兜住「取消 / 超时 / 违约」三条结束路径里的超时这一条，避免物品被长期锁定。</p>
 *
 * <p>需要启动类上的 {@code @EnableScheduling} 才生效。</p>
 */
@Component
public class OrderTimeoutTask {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutTask.class);

    private final OrderService orderService;

    public OrderTimeoutTask(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 每 5 分钟执行一次：关闭超时未确认的流转单。
     *
     * <p>用 fixedDelay 而非 fixedRate：上一轮跑完再等 5 分钟，避免任务堆叠。</p>
     */
    @Scheduled(fixedDelay = 5 * 60 * 1000L)
    public void closeTimeoutOrders() {
        try {
            int closed = orderService.closeTimeoutOrders();
            if (closed > 0) {
                log.info("超时关单任务：本次关闭 {} 单", closed);
            }
        } catch (Exception e) {
            // 定时任务异常不能外抛，否则会被调度器吞掉且难以定位
            log.error("超时关单任务执行异常", e);
        }
    }
}
