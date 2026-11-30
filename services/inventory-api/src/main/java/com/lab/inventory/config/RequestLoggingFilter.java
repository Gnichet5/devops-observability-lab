package com.lab.inventory.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long startNanos = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            Object bestPattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String route = bestPattern != null ? bestPattern.toString() : request.getRequestURI();
            String method = request.getMethod();
            String status = String.valueOf(response.getStatus());

            MDC.put("method", method);
            MDC.put("route", route);
            MDC.put("status", status);
            MDC.put("duration_ms", String.valueOf(durationMs));
            try {
                log.info("HTTP {} {} completed with status {} in {} ms",
                        method, route, status, durationMs);
            } finally {
                MDC.remove("method");
                MDC.remove("route");
                MDC.remove("status");
                MDC.remove("duration_ms");
            }
        }
    }
}
