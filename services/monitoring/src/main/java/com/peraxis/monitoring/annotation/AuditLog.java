package com.peraxis.monitoring.annotation;

import java.lang.annotation.*;

/**
 * Marks a method for automatic audit logging via AuditLogAspect.
 *
 * Usage:
 * <pre>
 *   {@literal @}AuditLog(action = "USER_LOGIN_SUCCESS", entityType = "USER")
 *   public AuthResponse login(LoginRequest request) { ... }
 * </pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {

    /** The action name, e.g. "USER_LOGIN_SUCCESS" */
    String action();

    /** The entity type, e.g. "USER", "ORDER", "PRODUCT" */
    String entityType() default "SYSTEM";

    /** SpEL expression to extract the entity ID from method args, e.g. "#request.email" */
    String entityIdExpr() default "";

    /** Whether to log the method return value as data */
    boolean logResult() default false;

    /** Whether to log the method arguments as data */
    boolean logArgs() default false;
}
