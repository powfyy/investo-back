package com.github.powfyy.investo.common.internal;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.Locale;

@Slf4j
@Aspect
@Component
class ScheduledLoggingAspect {

    @Around("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object logExecution(ProceedingJoinPoint invocation) throws Throwable {
        String className = ClassUtils.getUserClass(invocation.getTarget()).getSimpleName();
        String clientId = String.join("-", StringUtils.splitByCharacterTypeCamelCase(className)).toLowerCase(Locale.ROOT);
        String method = invocation.getSignature().getName();
        try (var context = new LogContext(clientId)) {
            log.info("START {}.{}", className, method);
            try {
                return invocation.proceed();
            } catch (Throwable ex) {
                log.error("FAILED {}.{}", className, method, ex);
                throw ex;
            } finally {
                log.info("END {}.{}", className, method);
            }
        }
    }
}
