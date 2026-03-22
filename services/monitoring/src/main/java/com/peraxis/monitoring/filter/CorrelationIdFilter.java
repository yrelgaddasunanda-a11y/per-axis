package com.peraxis.monitoring.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Reads or generates X-Correlation-ID, sets it in MDC so every log line
 * in the request thread automatically includes it, then echoes it back
 * in the response header.
 *
 * Priority: highest — runs before all other filters.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER     = "X-Correlation-ID";
    public static final String MDC_KEY    = "correlationId";
    public static final String MDC_PATH   = "requestPath";
    public static final String MDC_METHOD = "httpMethod";

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        String correlationId = req.getHeader(HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Extract userId from JWT if already set (by security filter upstream)
        String userId = req.getHeader("X-User-ID");

        MDC.put(MDC_KEY,    correlationId);
        MDC.put("userId",   userId != null ? userId : "anonymous");
        MDC.put(MDC_PATH,   req.getRequestURI());
        MDC.put(MDC_METHOD, req.getMethod());

        res.setHeader(HEADER, correlationId);

        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove(MDC_KEY);
            MDC.remove("userId");
            MDC.remove(MDC_PATH);
            MDC.remove(MDC_METHOD);
        }
    }
}
