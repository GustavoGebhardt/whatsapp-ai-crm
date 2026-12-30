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
            return new AgentSettings(
                    "Ateliê Lume",
                    "Olá! Sou a assistente do Ateliê Lume. Posso ajudar com orçamento, visita ao showroom ou um projeto de iluminação. Como posso te chamar e o que você procura?",
                    70,
                    6,
                    8000,
                    2,
                    true,
                    Instant.now()
            );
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
    void readsBrazilianThousandsAsThousands() {
        QualificationResult dotted = qualifyBudget("Até R$ 10.000");
        QualificationResult words = qualifyBudget("Até R$ 10 mil");

        assertThat(dotted.budget()).isEqualTo("R$ 10.000");
        assertThat(dotted.score()).isEqualTo(words.score());
    }

    @Test
    void doesNotMistakeADeadlineForABudget() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Ana", "Quero um orçamento, preciso em 30 dias", List.of(), false));

        assertThat(result.timeline()).isEqualTo("ESTE_MES");
        assertThat(result.budget()).isNull();
        assertThat(result.complete()).isFalse();
    }

    private QualificationResult qualifyBudget(String budget) {
        return agent.qualify(new QualificationRequest(
                "Ana", "Preciso resolver ainda este mês", List.of("Quero um orçamento para a sala", budget), false));
    }

    @Test
    void noticesWhenTheCustomerAsksForAPerson() {
        for (String message : List.of("Quero falar com uma pessoa", "quero um atendente", "posso conversar com alguém?",
                "I want to talk to a real person")) {
            assertThat(ask(message).personRequested()).as(message).isTrue();
        }
        for (String message : List.of("Quero um orçamento para a sala", "É para uma pessoa idosa", "Sou especialista em iluminação")) {
            assertThat(ask(message).personRequested()).as(message).isFalse();
        }
    }

    private QualificationResult ask(String message) {
        return agent.qualify(new QualificationRequest("Ana", message, List.of(), false));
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

    @Test
    void repliesAndSummarizesInEnglishWhenLocaleIsEnglish() {
        QualificationResult first = agent.qualify(new QualificationRequest(
                "Alex Morgan",
                "I need a quote for the living room",
                List.of(),
                false,
                "en"
        ));
        QualificationResult complete = agent.qualify(new QualificationRequest(
                "Alex Morgan",
                "I need this resolved still this month",
                List.of(
                        "CUSTOMER: I need a quote for the living room",
                        "AI: Great. So I can suggest the right pieces, what investment range do you have in mind for this project?",
                        "CUSTOMER: up to R$ 9 thousand"
                ),
                false,
                "en"
        ));

        assertThat(first.intent()).isEqualTo("ORCAMENTO");
        assertThat(first.reply()).contains("investment range");
        assertThat(first.reply()).doesNotContain("investimento");
        assertThat(complete.budget()).isEqualTo("R$ 9 thousand");
        assertThat(complete.timeline()).isEqualTo("ESTE_MES");
        assertThat(complete.complete()).isTrue();
        assertThat(complete.score()).isBetween(70, 96);
        assertThat(complete.reply()).contains("specialist");
        assertThat(complete.summary()).contains("asked for a quote");
        assertThat(complete.summary()).contains("R$ 9 thousand");
        assertThat(complete.summary()).contains("this month");
        assertThat(complete.summary()).doesNotContain("orçamento");
    }

    @Test
    void greetsInEnglishWhenLocaleIsEnglish() {
        QualificationResult result = agent.qualify(new QualificationRequest(
                "Alex Morgan",
                "Hello, I need some help",
                List.of(),
                false,
                "en"
        ));

        assertThat(result.intent()).isNull();
        assertThat(result.reply()).startsWith("Hello!");
        assertThat(result.summary()).contains("has not said what they are looking for");
    }
}
