package com.gustavogebhardt.atende.analytics.internal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KpiRepository {

    private final JdbcTemplate jdbcTemplate;

    public KpiRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Double averageResponseMs() {
        return jdbcTemplate.queryForObject("select avg(response_ms) from response_timings", Double.class);
    }

    public long inboundCount() {
        Long count = jdbcTemplate.queryForObject("select count(*) from messages where direction = 'IN'", Long.class);
        return count == null ? 0 : count;
    }
}
