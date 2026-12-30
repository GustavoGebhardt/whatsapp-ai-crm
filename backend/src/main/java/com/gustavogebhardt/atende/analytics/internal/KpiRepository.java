package com.gustavogebhardt.atende.analytics.internal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/** Read-only aggregates over the stored data. PostgreSQL does the counting. */
@Repository
public class KpiRepository {

    private final JdbcTemplate jdbcTemplate;

    public KpiRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Long> conversationsByStatus() {
        return countBy("select status as label, count(*) as total from conversations group by status");
    }

    public Map<String, Long> leadsByStage() {
        return countBy("select stage as label, count(*) as total from leads group by stage");
    }

    public long qualifiedLeads() {
        return count("select count(*) from leads where qualified");
    }

    public long inboundMessages() {
        return count("select count(*) from messages where direction = 'IN'");
    }

    public long handoffs() {
        return count("select count(*) from handoff_records");
    }

    /** One conversation can be handed off more than once; the rate counts it once. */
    public long conversationsHandedOff() {
        return count("select count(distinct conversation_id) from handoff_records");
    }

    public double averageResponseMs() {
        Double average = jdbcTemplate.queryForObject("select avg(response_ms) from response_timings", Double.class);
        return average == null ? 0 : average;
    }

    /** Conversations started per local day, from the first day on. Days without any are absent. */
    public Map<String, Long> conversationsByDaySince(LocalDate firstDay, ZoneId zone) {
        return countBy(
                """
                select (created_at at time zone ?)::date::text as label, count(*) as total
                from conversations
                where created_at >= ?
                group by 1
                """,
                zone.getId(),
                firstDay.atStartOfDay(zone).toOffsetDateTime()
        );
    }

    private long count(String sql) {
        Long total = jdbcTemplate.queryForObject(sql, Long.class);
        return total == null ? 0 : total;
    }

    private Map<String, Long> countBy(String sql, Object... args) {
        Map<String, Long> counts = new LinkedHashMap<>();
        jdbcTemplate.query(sql, row -> {
            counts.put(row.getString("label"), row.getLong("total"));
        }, args);
        return counts;
    }
}
