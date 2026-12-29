package com.gustavogebhardt.atende.analytics.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.conversation.ConversationStatus;
import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.crm.LeadView;
import com.gustavogebhardt.atende.handoff.HandoffService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ConversationQueryService conversations;
    private final LeadService leads;
    private final HandoffService handoffs;
    private final KpiRepository kpis;

    public DashboardController(
            ConversationQueryService conversations,
            LeadService leads,
            HandoffService handoffs,
            KpiRepository kpis
    ) {
        this.conversations = conversations;
        this.leads = leads;
        this.handoffs = handoffs;
        this.kpis = kpis;
    }

    @GetMapping("/kpis")
    public KpiResponse kpis() {
        List<ConversationQueryService.ConversationSummary> all = conversations.list("ALL");
        long volume = all.size();
        long waiting = all.stream().filter(c -> c.status() == ConversationStatus.WAITING_HUMAN).count();
        long assigned = all.stream().filter(c -> c.status() == ConversationStatus.ASSIGNED).count();
        long handoffCount = handoffs.count();
        double handoffRate = volume == 0 ? 0 : (double) handoffCount / volume;
        Double avg = kpis.averageResponseMs();
        List<LeadView> leadViews = leads.listAll();
        Map<String, Long> pipeline = leadViews.stream()
                .collect(Collectors.groupingBy(l -> l.stage().name(), Collectors.counting()));
        long qualified = leadViews.stream().filter(LeadView::qualified).count();
        return new KpiResponse(
                volume,
                kpis.inboundCount(),
                waiting,
                assigned,
                handoffCount,
                Math.round(handoffRate * 1000.0) / 10.0,
                avg == null ? 0 : Math.round(avg),
                qualified,
                pipeline,
                volumeByDay()
        );
    }

    private List<KpiRepository.DailyCount> volumeByDay() {
        Map<String, Long> counted = kpis.conversationsByDay().stream()
                .collect(Collectors.toMap(KpiRepository.DailyCount::day, KpiRepository.DailyCount::conversations));
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        List<KpiRepository.DailyCount> series = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            String day = today.minusDays(offset).toString();
            series.add(new KpiRepository.DailyCount(day, counted.getOrDefault(day, 0L)));
        }
        return series;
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
            List<KpiRepository.DailyCount> volumeByDay
    ) {
    }
}
