package com.blossomcare.hospital.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom annotation marking clinical service methods whose execution telemetry
 * and latency are intercepted via {@link ClinicalAuditAspect} (Spring AOP).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ClinicalAudit {
    String action() default "";
}
