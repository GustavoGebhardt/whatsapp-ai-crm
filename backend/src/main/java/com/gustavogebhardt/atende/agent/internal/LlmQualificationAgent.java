package com.gustavogebhardt.atende.agent.internal;

import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.gustavogebhardt.atende.shared.DemoLocale;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "atende.ai.provider", havingValue = "openai")
public class LlmQualificationAgent {

    private final ChatClient chatClient;
    private final AgentSettingsService settingsService;

    public LlmQualificationAgent(ChatClient.Builder chatClientBuilder, AgentSettingsService settingsService) {
        this.chatClient = chatClientBuilder.build();
        this.settingsService = settingsService;
    }

    public QualificationResult qualify(QualificationRequest request) {
        var settings = settingsService.current();
        boolean english = DemoLocale.english(request.locale());
        LlmPayload payload = chatClient.prompt()
                .system(english
                        ? """
                        You are the virtual assistant for %s, a lighting studio.
                        Qualify the lead from the conversation. Reply in English and write the summary in English.
                        Extract intent (ORCAMENTO, VISITA, SUPORTE, COMPRA, PROJETO or null),
                        budget, timeline (URGENTE, ESTE_MES, FLEXIVEL, COM_A_OBRA or null),
                        a score from 0 to 100, a short summary, a reply to the customer, and complete=true
                        when intent, budget, and timeline are clear.
                        Ask one question at a time. Do not invent prices.
                        """.formatted(settings.businessName())
                        : """
                        Você é o atendente virtual do %s, um ateliê de iluminação.
                        Qualifique o lead a partir da conversa. Responda em português do Brasil.
                        Extraia intent (ORCAMENTO, VISITA, SUPORTE, COMPRA, PROJETO ou null),
                        budget, timeline (URGENTE, ESTE_MES, FLEXIVEL, COM_A_OBRA ou null),
                        score de 0 a 100, summary curto, reply ao cliente e complete=true
                        quando intenção, orçamento e prazo estiverem claros.
                        Faça uma pergunta por vez. Não invente preços.
                        """.formatted(settings.businessName()))
                .user((english
                        ? """
                        Customer: %s
                        History:
                        %s
                        Latest message:
                        %s
                        """
                        : """
                        Cliente: %s
                        Histórico:
                        %s
                        Última mensagem:
                        %s
                        """).formatted(
                        request.customerName() == null
                                ? (english ? "not provided" : "não informado")
                                : request.customerName(),
                        String.join("\n", request.history()),
                        request.latestMessage()
                ))
                .call()
                .entity(LlmPayload.class);

        if (payload == null) {
            throw new IllegalStateException("O modelo não devolveu uma qualificação estruturada.");
        }
        int score = Math.max(0, Math.min(100, payload.score()));
        return new QualificationResult(
                blankToNull(payload.intent()),
                blankToNull(payload.budget()),
                blankToNull(payload.timeline()),
                score,
                payload.summary() == null ? "" : payload.summary(),
                payload.reply() == null || payload.reply().isBlank()
                        ? DemoQualificationAgent.greetingFor(settings, english)
                        : payload.reply(),
                payload.complete(),
                "LLM"
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() || "null".equalsIgnoreCase(value) ? null : value;
    }

    public record LlmPayload(
            String intent,
            String budget,
            String timeline,
            int score,
            String summary,
            String reply,
            boolean complete
    ) {
    }
}
