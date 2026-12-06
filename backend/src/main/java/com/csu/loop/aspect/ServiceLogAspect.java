package com.csu.loop.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Service 层日志切面。
 *
 * <p>演示 AOP 的用法：在不改动业务代码的前提下，给所有 Service 方法
 * 统一加上"入参、出参、耗时、异常"的日志。</p>
 *
 * <p>几个概念对照：</p>
 * <ul>
 *   <li><b>切点 Pointcut</b>：在哪里切 —— 见 {@link #servicePointcut()}；</li>
 *   <li><b>通知 Advice</b>：切了之后干什么 —— 见 {@link #logAround}，{@code @Around} 最灵活，
 *       可以同时拿到入参、返回值，还能控制是否继续执行；</li>
 *   <li><b>连接点 JoinPoint</b>：被切中的那个具体方法调用。</li>
 * </ul>
 *
 * <p>注意：切面里一定要 {@code proceed()} 把请求放行，否则业务方法不会被执行。</p>
 */
@Aspect
@Component
public class ServiceLogAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceLogAspect.class);

    /**
     * 切点表达式：com.csu.loop.service.impl 包下所有类的所有 public 方法。
     *
     * <p>表达式拆解：</p>
     * <pre>
     *   execution(  *          com.csu.loop.service.impl..*.*(..)  )
     *               │          │                          │  └─ (..) 任意参数
     *               │          │                          └──── 任意方法名
     *               │          └─────────────── impl 包及其子包下的任意类
     *               └──── 任意返回值类型
     * </pre>
     */
    @Pointcut("execution(* com.csu.loop.service.impl..*.*(..))")
    public void servicePointcut() {
        // 切点方法体为空，只作为 @Around / @Before 的引用锚点
    }

    /**
     * 环绕通知：方法执行前后都能插一脚。
     *
     * @param joinPoint 连接点，通过它拿到方法签名、参数，并调用 proceed() 执行原方法
     * @return 原方法的返回值，必须原样返回，否则调用方拿不到结果
     * @throws Throwable 原方法抛出的异常要原样往上抛，不能吞掉
     */
    @Around("servicePointcut()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getTarget().getClass().getSimpleName()
                + "." + joinPoint.getSignature().getName();

        // 入参在日志里只打印前 200 字符，避免大对象刷屏或泄露敏感字段
        log.info("[Service 入参] {} args={}", method, brief(Arrays.toString(joinPoint.getArgs())));

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            log.info("[Service 出参] {} cost={}ms", method, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable e) {
            // 异常要记下来再抛出去，让全局异常处理器去决定怎么响应前端
            log.error("[Service 异常] {} cost={}ms", method, System.currentTimeMillis() - start, e);
            throw e;
        }
    }

    /** 截断过长的日志内容，防止日志文件被单条记录撑爆 */
    private String brief(String text) {
        return text.length() <= 200 ? text : text.substring(0, 200) + "...(truncated)";
    }
}
