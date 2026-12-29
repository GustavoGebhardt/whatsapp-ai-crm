package com.gustavogebhardt.atende.analytics.internal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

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

    public List<DailyCount> conversationsByDay() {
        return jdbcTemplate.query(
                """
                select (created_at at time zone 'America/Sao_Paulo')::date as day, count(*) as total
                from conversations
                where (created_at at time zone 'America/Sao_Paulo')::date
                      >= (now() at time zone 'America/Sao_Paulo')::date - 6
                group by 1
                order by 1
                """,
                (rs, rowNum) -> new DailyCount(rs.getDate("day").toLocalDate().toString(), rs.getLong("total"))
        );
    }

    public record DailyCount(String day, long conversations) {
    }
}
