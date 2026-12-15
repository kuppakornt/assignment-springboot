package com.example.assignment.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_ACTION = "action";

    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String incomingRequestId = request.getHeader(REQUEST_ID_HEADER);
        String traceId = StringUtils.isNotBlank(incomingRequestId)
                ? StringUtils.left(StringUtils.trim(incomingRequestId), 64)
                : generateTraceId();

        String method = StringUtils.defaultIfBlank(request.getMethod(), "UNKNOWN");
        String uri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        String query = StringUtils.defaultIfBlank(request.getQueryString(), "-");
        String clientIp = resolveClientIp(request);
        String action = resolveAction(method, uri);

        long startNanos = System.nanoTime();
        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_ACTION, action);
        try {
            response.setHeader(REQUEST_ID_HEADER, traceId);
            log.info("event=http_request_received method={} uri={} query={} clientIp={}",
                    method, uri, query, clientIp);
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            log.info("event=http_request_completed method={} uri={} status={} durationMs={}",
                    method, uri, response.getStatus(), durationMs);
            MDC.clear();
        }
    }

    private String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
        if (StringUtils.isNotBlank(forwardedFor)) {
            return StringUtils.trim(StringUtils.substringBefore(forwardedFor, ","));
        }
        return StringUtils.defaultIfBlank(request.getRemoteAddr(), "unknown");
    }

    private String resolveAction(String method, String uri) {
        String normalizedUri = StringUtils.stripEnd(uri, "/");
        if ("/users".equals(normalizedUri)) {
            return switch (method) {
                case "GET" -> "GET_ALL_USERS";
                case "POST" -> "CREATE_USER";
                default -> method + "_USERS";
            };
        }
        if (normalizedUri.startsWith("/users/")) {
            return switch (method) {
                case "GET" -> "GET_USER_BY_ID";
                case "PUT" -> "UPDATE_USER";
                case "DELETE" -> "DELETE_USER";
                default -> method + "_USER";
            };
        }
        return method + "_REQUEST";
    }
}
