package com.gustavogebhardt.atende.analytics.internal;

import com.gustavogebhardt.atende.shared.Time;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Sao_Paulo");
    private static final int DAYS = 7;

    private final KpiRepository kpis;

    public DashboardController(KpiRepository kpis) {
        this.kpis = kpis;
    }

    @GetMapping("/kpis")
    public KpiResponse kpis() {
        Map<String, Long> byStatus = kpis.conversationsByStatus();
        long volume = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new KpiResponse(
                volume,
                kpis.inboundMessages(),
                byStatus.getOrDefault("WAITING_HUMAN", 0L),
                byStatus.getOrDefault("ASSIGNED", 0L),
                kpis.handoffs(),
                percent(kpis.conversationsHandedOff(), volume),
                Math.round(kpis.averageResponseMs()),
                kpis.qualifiedLeads(),
                kpis.leadsByStage(),
                volumeByDay()
        );
    }

    static double percent(long part, long total) {
        return total == 0 ? 0 : Math.round(part * 1000.0 / total) / 10.0;
    }

    private List<DailyCount> volumeByDay() {
        LocalDate firstDay = LocalDate.ofInstant(Time.now(), BUSINESS_ZONE).minusDays(DAYS - 1);
        Map<String, Long> counted = kpis.conversationsByDaySince(firstDay, BUSINESS_ZONE);
        return IntStream.range(0, DAYS)
                .mapToObj(offset -> firstDay.plusDays(offset).toString())
                .map(day -> new DailyCount(day, counted.getOrDefault(day, 0L)))
                .toList();
    }

    public record DailyCount(String day, long conversations) {
    }

    public record KpiResponse(
            long conversations,
            long inboundMessages,
            long waitingHuman,
            long assigned,
            long handoffs,
            double handoffRatePercent,
            long averageResponseMs,
            long qualifiedLeads,
            Map<String, Long> pipeline,
            List<DailyCount> volumeByDay
    ) {
    }
}
