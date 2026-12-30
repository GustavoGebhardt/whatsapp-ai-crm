package com.gustavogebhardt.atende.crm.internal;

import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.crm.LeadStage;
import com.gustavogebhardt.atende.crm.LeadView;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.Time;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JpaLeadService implements LeadService {

    private final LeadRepository leads;

    public JpaLeadService(LeadRepository leads) {
        this.leads = leads;
    }

    @Override
    @Transactional
    public LeadView ensureLead(UUID conversationId, String phone, String name) {
        return leads.findByConversationId(conversationId)
                .map(this::toView)
                .orElseGet(() -> toView(leads.save(new LeadEntity(
                        UUID.randomUUID(), conversationId, name, phone, LeadStage.NEW, Time.now()
                ))));
    }

    @Override
    @Transactional
    public LeadView applyQualification(
            UUID conversationId,
            String name,
            String intent,
            String budget,
            String timeline,
            Integer score,
            String summary,
            boolean qualified,
            String source
    ) {
        LeadEntity lead = leads.findByConversationIdForUpdate(conversationId)
                .orElseThrow(() -> ApiException.notFound("Lead não encontrado."));
        if (name != null && !name.isBlank()) {
            lead.setName(name);
        }
        if (intent != null) {
            lead.setIntent(intent);
        }
        if (budget != null) {
            lead.setBudget(budget);
        }
        if (timeline != null) {
            lead.setTimeline(timeline);
        }
        lead.setScore(score);
        lead.setSummary(summary);
        lead.setQualified(qualified);
        lead.setQualificationSource(source);
        if (lead.getStage() != LeadStage.WON && lead.getStage() != LeadStage.LOST && lead.getStage() != LeadStage.HANDOFF) {
            lead.setStage(qualified ? LeadStage.QUALIFIED : LeadStage.QUALIFYING);
        }
        lead.setUpdatedAt(Time.now());
        return toView(lead);
    }

    @Override
    @Transactional
    public LeadView updateStage(UUID leadId, LeadStage stage) {
        LeadEntity lead = leads.findByIdForUpdate(leadId)
                .orElseThrow(() -> ApiException.notFound("Lead não encontrado."));
        lead.setStage(stage);
        switch (stage) {
            case QUALIFIED, WON -> lead.setQualified(true);
            case NEW, QUALIFYING -> lead.setQualified(false);
            case HANDOFF, LOST -> { /* says nothing about qualification */ }
        }
        lead.setUpdatedAt(Time.now());
        return toView(lead);
    }

    @Override
    @Transactional
    public LeadView markHandoff(UUID conversationId) {
        LeadEntity lead = leads.findByConversationIdForUpdate(conversationId)
                .orElseThrow(() -> ApiException.notFound("Lead não encontrado."));
        if (lead.getStage() != LeadStage.WON && lead.getStage() != LeadStage.LOST) {
            lead.setStage(LeadStage.HANDOFF);
        }
        lead.setUpdatedAt(Time.now());
        return toView(lead);
    }

    @Override
    @Transactional
    public void markReturnedToAi(UUID conversationId) {
        leads.findByConversationIdForUpdate(conversationId)
                .filter(lead -> lead.getStage() == LeadStage.HANDOFF)
                .ifPresent(lead -> {
                    lead.setStage(lead.isQualified() ? LeadStage.QUALIFIED : LeadStage.QUALIFYING);
                    lead.setUpdatedAt(Time.now());
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LeadView> findByConversation(UUID conversationId) {
        return leads.findByConversationId(conversationId).map(this::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadView> listAll() {
        return leads.findAllByOrderByUpdatedAtDesc().stream().map(this::toView).toList();
    }

    private LeadView toView(LeadEntity lead) {
        return new LeadView(
                lead.getId(),
                lead.getConversationId(),
                lead.getName(),
                lead.getPhone(),
                lead.getIntent(),
                lead.getBudget(),
                lead.getTimeline(),
                lead.getScore(),
                lead.getSummary(),
                lead.getStage(),
                lead.isQualified(),
                lead.getQualificationSource(),
                lead.getUpdatedAt()
        );
    }
}
