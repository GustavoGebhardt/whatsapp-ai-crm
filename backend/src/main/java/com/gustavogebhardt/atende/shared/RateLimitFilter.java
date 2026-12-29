package com.gustavogebhardt.atende.shared;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private final int loginPerMinute;
    private final int webhookPerMinute;
    private final int simulatorPerMinute;
    private final JsonMapper jsonMapper;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${atende.rate-limit.login-per-minute:20}") int loginPerMinute,
            @Value("${atende.rate-limit.webhook-per-minute:180}") int webhookPerMinute,
            @Value("${atende.rate-limit.simulator-per-minute:90}") int simulatorPerMinute,
            JsonMapper jsonMapper
    ) {
        this.loginPerMinute = loginPerMinute;
        this.webhookPerMinute = webhookPerMinute;
        this.simulatorPerMinute = simulatorPerMinute;
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Integer limit = limitFor(request);
        if (limit != null && !allow(key(request), limit)) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(),
                    ApiError.of("RATE_LIMITED", "Muitas requisições. Tente novamente em instantes."));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private Integer limitFor(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.equals("/api/auth/login") && "POST".equalsIgnoreCase(request.getMethod())) {
            return loginPerMinute;
        }
        if (path.startsWith("/api/webhooks/")) {
            return webhookPerMinute;
        }
        if (path.startsWith("/api/simulator/")) {
            return simulatorPerMinute;
        }
        return null;
    }

    private String key(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
        return ip + "|" + request.getRequestURI();
    }

    private boolean allow(String key, int limit) {
        long now = Instant.now().toEpochMilli();
        long cutoff = now - 60_000;
        Deque<Long> deque = windows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.removeFirst();
            }
            if (deque.size() >= limit) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }
}
