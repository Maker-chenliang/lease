package com.maker.lease.web.admin.custom.aspect;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Order(3)   // 第3层，算耗时
@Component
public class PerformanceAspect {
    private static final long SLOW_THRESHOLD_MS = 500;

    @Autowired
    private HttpServletRequest request;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Around("execution(public * com.maker.lease.web.admin.controller..*.*(..))")
    public Object monitor(ProceedingJoinPoint joinPoint) throws Throwable{
        long begin=System.currentTimeMillis();
        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            throw e;
        }
        finally {
            long end =System.currentTimeMillis();
            long cost=end-begin;
            String api = request.getMethod() + " " + request.getRequestURI();
            if(cost>SLOW_THRESHOLD_MS){
                log.warn("慢接口 {} 耗时 {}ms", api, cost);
            }
            // 统计耗时
            try{
                stringRedisTemplate.opsForZSet().incrementScore("slow:api:Zset",api,cost);
            }catch (Exception e){
                log.warn("慢接口写入redis失败",e);
            }
        }
    }

}
