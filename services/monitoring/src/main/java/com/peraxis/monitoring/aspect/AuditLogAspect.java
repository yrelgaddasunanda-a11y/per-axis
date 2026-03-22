package com.peraxis.monitoring.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peraxis.monitoring.annotation.AuditLog;
import com.peraxis.monitoring.dto.AuditEventDto;
import com.peraxis.monitoring.filter.CorrelationIdFilter;
import com.peraxis.monitoring.kafka.AuditEventProducer;
import io.sentry.Sentry;
import io.sentry.SentryEvent;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * AOP Around aspect that intercepts methods annotated with {@code @AuditLog}.
 *
 * Automatically captures:
 *   - correlation ID from MDC
 *   - user ID from Spring SecurityContext
 *   - client IP from HttpServletRequest
 *   - method execution time
 *   - success/failure status
 *   - optional args and return value (controlled by annotation flags)
 *
 * Then publishes an {@code AuditEventDto} to Kafka topic "audit.events" asynchronously.
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLogAspect {

    private final AuditEventProducer         producer;
    private final ObjectMapper               objectMapper;

    @Value("${spring.application.name:unknown-service}")
    private String serviceName;

    private static final ExpressionParser SPEL = new SpelExpressionParser();

    @Around("@annotation(auditLogAnnotation)")
    public Object auditMethod(ProceedingJoinPoint pjp, AuditLog auditLogAnnotation) throws Throwable {

        Instant start = Instant.now();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId == null) correlationId = UUID.randomUUID().toString();

        String userId    = extractUserId();
        String ipAddress = extractIpAddress();
        String userAgent = extractUserAgent();

        MethodSignature sig    = (MethodSignature) pjp.getSignature();
        Method          method = sig.getMethod();
        Object[]        args   = pjp.getArgs();

        // Resolve entity ID via SpEL expression if provided
        String entityId = resolveEntityId(auditLogAnnotation.entityIdExpr(), method, args);
        if (entityId == null || entityId.isBlank()) entityId = userId != null ? userId : "SYSTEM";

        Map<String, Object> data = new HashMap<>();
        if (auditLogAnnotation.logArgs()) {
            try { data.put("args", summarize(args, objectMapper)); } catch (Exception e) { /* ignore */ }
        }

        // Log pre-execution
        log.info("[AUDIT] action={} entityType={} entityId={} userId={} correlationId={}",
                auditLogAnnotation.action(), auditLogAnnotation.entityType(), entityId, userId, correlationId);

        Object result = null;
        boolean success = true;
        String errorMessage = null;

        try {
            result = pjp.proceed();

            if (auditLogAnnotation.logResult() && result != null) {
                try { data.put("result", summarize(result, objectMapper)); } catch (Exception e) { /* ignore */ }
            }

        } catch (Throwable ex) {
            success      = false;
            errorMessage = ex.getMessage();

            // Enrich Sentry event with audit context
            SentryEvent sentryEvent = new SentryEvent(new RuntimeException(ex));
            sentryEvent.setTag("action",        auditLogAnnotation.action());
            sentryEvent.setTag("correlationId", correlationId);
            sentryEvent.setTag("userId",        userId);
            Sentry.captureEvent(sentryEvent);

            throw ex; // rethrow — don't swallow
        } finally {
            long durationMs = ChronoUnit.MILLIS.between(start, Instant.now());

            AuditEventDto event = AuditEventDto.builder()
                    .id(UUID.randomUUID().toString())
                    .service(serviceName)
                    .action(auditLogAnnotation.action())
                    .entityType(auditLogAnnotation.entityType())
                    .entityId(entityId)
                    .userId(userId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .correlationId(correlationId)
                    .processingTimeMs(durationMs)
                    .success(success)
                    .errorMessage(errorMessage)
                    .data(data.isEmpty() ? null : data)
                    .timestamp(Instant.now())
                    .build();

            producer.publish(event);
        }

        return result;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String extractUserId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) return auth.getName();
        } catch (Exception ignored) {}
        return MDC.get("userId");
    }

    private String extractIpAddress() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String ip = req.getHeader("X-Forwarded-For");
                if (ip != null && !ip.isBlank()) return ip.split(",")[0].trim();
                return req.getRemoteAddr();
            }
        } catch (Exception ignored) {}
        return "unknown";
    }

    private String extractUserAgent() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String ua = attrs.getRequest().getHeader("User-Agent");
                return ua != null && ua.length() > 250 ? ua.substring(0, 250) : ua;
            }
        } catch (Exception ignored) {}
        return "unknown";
    }

    private String resolveEntityId(String expr, Method method, Object[] args) {
        if (expr == null || expr.isBlank()) return null;
        try {
            EvaluationContext ctx = new StandardEvaluationContext();
            Parameter[] params = method.getParameters();
            for (int i = 0; i < params.length; i++) {
                ctx.setVariable(params[i].getName(), args[i]);
            }
            Object value = SPEL.parseExpression(expr).getValue(ctx);
            return value != null ? value.toString() : null;
        } catch (Exception e) {
            log.debug("[AUDIT] SpEL evaluation failed for expr='{}': {}", expr, e.getMessage());
            return null;
        }
    }

    private static String summarize(Object obj, ObjectMapper mapper) {
        try {
            String json = mapper.writeValueAsString(obj);
            return json.length() > 500 ? json.substring(0, 500) + "…" : json;
        } catch (Exception e) {
            return obj.toString();
        }
    }
}
