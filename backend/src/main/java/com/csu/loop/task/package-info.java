/**
 * 定时任务层。
 *
 * <p>放 @Scheduled 标注的周期任务，比如：</p>
 * <ul>
 *   <li>自动下架超期未处理的闲置物品；</li>
 *   <li>清理过期的 Redis 缓存 / 验证码；</li>
 *   <li>统计每日新增发布量。</li>
 * </ul>
 *
 * <p>使用前需要在启动类上加 @EnableScheduling 开启定时任务支持。</p>
 */
package com.csu.loop.task;
