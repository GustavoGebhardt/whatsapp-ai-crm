package com.gustavogebhardt.atende.agent;

import com.gustavogebhardt.atende.agent.internal.DemoQualificationAgent;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DemoQualificationAgentTest {

    private final DemoQualificationAgent agent = new DemoQualificationAgent(new AgentSettingsService() {
        @Override
        public AgentSettings current() {
            return new AgentSettings("Ateliê Lume", "Olá! Como posso ajudar?", 70, 6, 8000, 2, true, Instant.now());
        }

        @Override
        public AgentSettings update(AgentSettingsUpdate update) {
            return current();
        }
    });

    @Test
    void qualifiesWhenIntentBudgetAndTimelineArePresent() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Helena",
                "Preciso resolver ainda este mês",
                List.of("Quero um orçamento", "Até R$ 12 mil"),
                false
        ));

        assertThat(result.intent()).isEqualTo("ORCAMENTO");
        assertThat(result.budget()).isEqualTo("R$ 12 mil");
        assertThat(result.timeline()).isEqualTo("ESTE_MES");
        assertThat(result.complete()).isTrue();
        assertThat(result.score()).isBetween(70, 96);
        assertThat(result.summary()).contains("pediu um orçamento");
        assertThat(result.summary()).contains("R$ 12 mil");
        assertThat(result.summary()).doesNotContain("Score");
        assertThat(result.summary()).doesNotContain("pontos");
        assertThat(result.source()).isEqualTo("DEMO");
    }

    @Test
    void scoresALowerBudgetBelowAHigherOne() {
        QualificationResult modest = agent.qualify(new QualificationRequest(
                "Ana",
                "Preciso resolver ainda este mês",
                List.of("Quero um orçamento para a sala", "Até R$ 3 mil"),
                false
        ));
        QualificationResult higher = agent.qualify(new QualificationRequest(
                "Ana",
                "Preciso resolver ainda este mês",
                List.of("Quero um orçamento para a sala", "Até R$ 18 mil"),
                false
        ));

        assertThat(modest.complete()).isTrue();
        assertThat(higher.score()).isGreaterThan(modest.score());
        assertThat(higher.score()).isLessThan(100);
    }

    @Test
    void ignoresAssistantQuestionsWhenReadingCustomerTimeline() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Ana",
                "Preciso resolver ainda este mês",
                List.of(
                        "CUSTOMER: Quero um orçamento",
                        "AI: algo urgente, ainda neste mês, ou com mais flexibilidade?",
                        "CUSTOMER: até R$ 9 mil"
                ),
                false
        ));

        assertThat(result.budget()).isEqualTo("R$ 9 mil");
        assertThat(result.timeline()).isEqualTo("ESTE_MES");
    }

    @Test
    void asksForBudgetWhenIntentIsKnown() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Lívia",
                "Quero um projeto de iluminação",
                List.of(),
                false
        ));

        assertThat(result.intent()).isEqualTo("PROJETO");
        assertThat(result.complete()).isFalse();
        assertThat(result.reply()).contains("investimento");
    }

    @Test
    void writesAReadableSummaryWhenNothingWasQualifiedYet() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Falha Demo",
                "Olá, preciso de ajuda",
                List.of(),
                false
        ));

        assertThat(result.intent()).isNull();
        assertThat(result.summary()).isEqualTo("Falha Demo ainda não disse o que procura, nem falou de orçamento ou prazo.");
    }
}
