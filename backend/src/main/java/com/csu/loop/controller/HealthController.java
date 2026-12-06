package com.csu.loop.controller;

import com.csu.loop.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 探活接口。
 *
 * <p>骨架阶段唯一的 Controller，用来验证服务能正常启动、路由能通。
 * 后续接入监控系统时，健康检查 / 负载均衡都会打这个地址。</p>
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * GET /api/health
     *
     * <p>返回 {@code {"code":0,"msg":"ok"}}。
     * 这里 data 为 null，配合 {@link Result} 上的
     * {@code @JsonInclude(NON_NULL)}，序列化后不会出现 data 字段。</p>
     */
    @GetMapping("/health")
    public Result<Void> health() {
        return Result.ok();
    }
}
