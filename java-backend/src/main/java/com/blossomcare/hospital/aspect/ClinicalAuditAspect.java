package com.blossomcare.hospital.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Spring Aspect-Oriented Programming (AOP) component intercepting methods annotated
 * with {@link ClinicalAudit} to record execution duration and clinical outcome telemetry
 * without coupling logging concerns into business logic.
 */
@Aspect
@Component
public class ClinicalAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(ClinicalAuditAspect.class);

    @Around("@annotation(clinicalAudit)")
    public Object traceClinicalOperation(ProceedingJoinPoint joinPoint, ClinicalAudit clinicalAudit) throws Throwable {
        long startNanos = System.nanoTime();
        String methodName = joinPoint.getSignature().toShortString();
        String actionLabel = clinicalAudit.action().isBlank() ? methodName : clinicalAudit.action();
        try {
            Object result = joinPoint.proceed();
            long elapsedMicros = (System.nanoTime() - startNanos) / 1_000L;
            log.debug("[AOP AUDIT] Action='{}' | Method={} | Status=SUCCESS | Duration={}µs",
                    actionLabel, methodName, elapsedMicros);
            return result;
        } catch (Throwable ex) {
            long elapsedMicros = (System.nanoTime() - startNanos) / 1_000L;
            log.warn("[AOP AUDIT] Action='{}' | Method={} | Status=REJECTED ({}) | Duration={}µs",
                    actionLabel, methodName, ex.getClass().getSimpleName(), elapsedMicros);
            throw ex;
        }
    }
}
