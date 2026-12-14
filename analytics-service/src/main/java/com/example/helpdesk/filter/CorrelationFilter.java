package com.example.helpdesk.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String id = clean(
                request.getHeader("X-Correlation-Id")
        );

        response.setHeader("X-Correlation-Id", id);

        MDC.put("correlationId", id);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }

    static String clean(String raw) {

        if (raw == null || raw.isBlank() || raw.length() > 64) {
            return UUID.randomUUID().toString();
        }

        if (raw.chars().anyMatch(Character::isWhitespace)) {
            return UUID.randomUUID().toString();
        }

        return raw;
    }

    public static String correlation() {

        String id = MDC.get("correlationId");

        return id == null || id.isBlank()
                ? "missing"
                : id;
    }
}