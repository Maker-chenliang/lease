package com.maker.lease.web.admin.custom.aspect;

import com.alibaba.fastjson.JSON;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.result.Result;
import com.maker.lease.common.result.ResultCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Aspect
@Order(1)   // 最外层，先异常
@Component
public class GlobalExceptionAspect {

    /**
     * 切 Service + Controller。
     * Service 层：记录异常类型、位置、参数后继续上抛（直接返回 Result 会和服务方法
     * 的返回类型冲突）。Controller 层：捕获后统一转成 Result 返回给前端。
     */
    @Around("execution(* com.maker.lease.web.admin.service..*.*(..)) " +
            "|| execution(public * com.maker.lease.web.admin.controller..*.*(..))")
    public Object handleException(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            String location = joinPoint.getSignature().getDeclaringType().getSimpleName()
                    + "." + joinPoint.getSignature().getName(); // 获取类名和方法名

            // 记录异常类型、位置、参数
            if (e instanceof LeaseException) {
                log.warn("业务异常 [{}] 参数={} 原因={}",
                        location, toJson(joinPoint.getArgs()), e.getMessage());
            } else {
                log.error("系统异常 [{}] 类型={} 参数={}",
                        location, e.getClass().getName(), toJson(joinPoint.getArgs()), e);
            }

            if (!isController(joinPoint)) {
                throw e;   // Service 层上抛到 Controller 层
            }

            // Controller 层：统一返回 Result 前端
            if (e instanceof LeaseException le) {
                return Result.fail(null, le.getCode(), le.getMessage());
            }
            return Result.build(null, ResultCodeEnum.SERVICE_ERROR);
        }
    }

    private boolean isController(ProceedingJoinPoint joinPoint) {
        return joinPoint.getTarget().getClass().isAnnotationPresent(RestController.class);
    }

    /** 参数转 JSON */
    private String toJson(Object obj) {
        try {
            return JSON.toJSONString(obj);
        } catch (Exception e) {
            return "序列化失败";
        }
    }
}