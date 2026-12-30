package com.gustavogebhardt.atende.shared;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private static final Instant START = Instant.parse("2026-12-29T12:00:00Z");

    private final RateLimitFilter filter = new RateLimitFilter(2, 2, 2, JsonMapper.builder().build());

    @AfterEach
    void restoreClock() {
        Time.setClock(Clock.systemUTC());
    }

    @Test
    void limitsEachClientAndAllowsAgainAfterTheWindow() throws Exception {
        at(0);
        assertThat(request("10.0.0.1", "/api/auth/login")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/auth/login")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/auth/login")).isEqualTo(429);
        assertThat(request("10.0.0.2", "/api/auth/login")).isEqualTo(200);
        at(60);
        assertThat(request("10.0.0.1", "/api/auth/login")).isEqualTo(200);
    }

    @Test
    void encodedPathAndForgedHeaderDoNotEscapeTheLimit() throws Exception {
        at(0);
        assertThat(request("10.0.0.1", "/api/auth/login")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/auth/%6Cogin")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/auth/%6Cogin")).isEqualTo(429);
        assertThat(request("10.0.0.1", "/api/auth/login", "203.0.113.9")).isEqualTo(429);
    }

    @Test
    void differentPathsShareTheLimitOfTheirGroup() throws Exception {
        at(0);
        assertThat(request("10.0.0.1", "/api/webhooks/a")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/webhooks/b")).isEqualTo(200);
        assertThat(request("10.0.0.1", "/api/webhooks/c")).isEqualTo(429);
    }

    @Test
    void forgetsClientsThatStoppedCalling() throws Exception {
        at(0);
        for (int i = 0; i < 200; i++) {
            request("10.0.1." + i, "/api/auth/login");
        }
        assertThat(filter.trackedClients()).isEqualTo(200);
        at(61);
        request("10.0.0.1", "/api/auth/login");
        assertThat(filter.trackedClients()).isEqualTo(1);
    }

    private static void at(int seconds) {
        Time.setClock(Clock.fixed(START.plusSeconds(seconds), ZoneOffset.UTC));
    }

    private int request(String address, String uri) throws Exception {
        return request(address, uri, null);
    }

    private int request(String address, String uri, String forwardedFor) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.setRemoteAddr(address);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
