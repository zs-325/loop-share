/**
 * Service 实现层。
 *
 * <p>业务逻辑真正落地的地方：参数校验、业务规则判断、事务边界、调用多个 Mapper 组合数据。</p>
 *
 * <p>约定：</p>
 * <ul>
 *   <li>类上加 {@code @Service}，方法上加 {@code @Transactional}（写操作需要）；</li>
 *   <li>业务规则不满足时抛 {@code BizException}，由全局异常处理器统一翻译成 JSON；</li>
 *   <li>实现类命名统一为 {@code XxxServiceImpl}，与接口 {@code XxxService} 对应。</li>
 * </ul>
 */
package com.csu.loop.service.impl;
