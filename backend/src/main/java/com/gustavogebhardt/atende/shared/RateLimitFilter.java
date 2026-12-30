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
import org.springframework.web.util.UrlPathHelper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Sliding one-minute window per client address and endpoint group, kept in memory for a single
 * instance. {@code server.forward-headers-strategy} resolves the address behind a proxy.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000;

    private final int loginPerMinute;
    private final int webhookPerMinute;
    private final int simulatorPerMinute;
    private final JsonMapper jsonMapper;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();
    private final AtomicLong nextCleanup = new AtomicLong();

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
        Rule rule = ruleFor(request);
        if (rule != null && !allow(rule.name() + "|" + request.getRemoteAddr(), rule.perMinute())) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(),
                    ApiError.of("RATE_LIMITED", "Muitas requisições. Tente novamente em instantes."));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private Rule ruleFor(HttpServletRequest request) {
        // The decoded path, as the controllers see it. The raw URI would let /api/auth/%6Cogin through.
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        if (path.equals("/api/auth/login") && "POST".equalsIgnoreCase(request.getMethod())) {
            return new Rule("login", loginPerMinute);
        }
        if (path.startsWith("/api/webhooks/")) {
            return new Rule("webhook", webhookPerMinute);
        }
        if (path.startsWith("/api/simulator/")) {
            return new Rule("simulator", simulatorPerMinute);
        }
        return null;
    }

    private boolean allow(String key, int limit) {
        long now = Time.now().toEpochMilli();
        forgetIdleClients(now);
        boolean[] allowed = new boolean[1];
        windows.compute(key, (ignored, existing) -> {
            Deque<Long> hits = existing == null ? new ArrayDeque<>() : existing;
            while (!hits.isEmpty() && hits.peekFirst() <= now - WINDOW_MS) {
                hits.removeFirst();
            }
            allowed[0] = hits.size() < limit;
            if (allowed[0]) {
                hits.addLast(now);
            }
            return hits;
        });
        return allowed[0];
    }

    /** Once per window, drops clients with no recent request so the map cannot grow forever. */
    private void forgetIdleClients(long now) {
        long due = nextCleanup.get();
        if (now < due || !nextCleanup.compareAndSet(due, now + WINDOW_MS)) {
            return;
        }
        for (String key : windows.keySet()) {
            windows.computeIfPresent(key, (ignored, hits) ->
                    hits.isEmpty() || hits.peekLast() <= now - WINDOW_MS ? null : hits);
        }
    }

    int trackedClients() {
        return windows.size();
    }

    private record Rule(String name, int perMinute) {
    }
}
