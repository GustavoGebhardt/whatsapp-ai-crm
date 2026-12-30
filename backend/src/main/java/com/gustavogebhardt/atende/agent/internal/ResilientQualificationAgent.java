package com.gustavogebhardt.atende.agent.internal;

import com.gustavogebhardt.atende.agent.QualificationAgent;
import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.gustavogebhardt.atende.shared.DemoLocale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class ResilientQualificationAgent implements QualificationAgent {

    private static final Logger log = LoggerFactory.getLogger(ResilientQualificationAgent.class);

    private final DemoQualificationAgent demoAgent;
    private final ObjectProvider<LlmQualificationAgent> llmAgent;
    private final AgentSettingsService settingsService;
    private final String provider;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ResilientQualificationAgent(
            DemoQualificationAgent demoAgent,
            ObjectProvider<LlmQualificationAgent> llmAgent,
            AgentSettingsService settingsService,
            @Value("${atende.ai.provider:demo}") String provider
    ) {
        this.demoAgent = demoAgent;
        this.llmAgent = llmAgent;
        this.settingsService = settingsService;
        this.provider = provider;
    }

    @Override
    public QualificationResult qualify(QualificationRequest request) {
        AgentSettings settings = settingsService.current();
        boolean simulatedFailure = request.forceFailure() || looksLikeSimulatedFailure(request.latestMessage());
        LlmQualificationAgent llm = llmAgent.getIfAvailable();
        boolean useLlm = "openai".equalsIgnoreCase(provider) && llm != null;

        // Asking for a person needs no model: the answer is always the same.
        if (!simulatedFailure && (!useLlm || DemoQualificationAgent.asksForPerson(request.latestMessage()))) {
            return demoAgent.qualify(request);
        }

        Exception last = simulatedFailure
                ? new AiUnavailableException("Falha de IA simulada para demonstração.")
                : null;
        if (!simulatedFailure) {
            int attempts = Math.max(1, settings.aiMaxRetries() + 1);
            for (int i = 0; i < attempts; i++) {
                try {
                    return callWithTimeout(() -> llm.qualify(request), settings.aiTimeoutMs());
                } catch (Exception ex) {
                    last = ex;
                    log.warn("LLM qualification attempt {} failed: {}", i + 1, ex.getMessage());
                }
            }
        }
        log.warn("Falling back to rules after AI failure: {}", last == null ? "unknown" : last.getMessage());
        QualificationResult fallback = demoAgent.qualify(request);
        String reply = fallback.reply();
        if (settings.handoffOnAiFailure()) {
            reply = DemoLocale.english(request.locale())
                    ? "I hit a temporary issue just now. I'll ask a human agent to continue with you."
                    : "Tive uma instabilidade agora. Vou pedir para um atendente humano continuar com você.";
        }
        return new QualificationResult(
                fallback.intent(),
                fallback.budget(),
                fallback.timeline(),
                fallback.score(),
                fallback.summary(),
                reply,
                fallback.complete(),
                fallback.personRequested(),
                "FALLBACK"
        );
    }

    private QualificationResult callWithTimeout(Callable<QualificationResult> task, int timeoutMs) throws Exception {
        Future<QualificationResult> future = executor.submit(task);
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new AiUnavailableException("Tempo esgotado ao consultar o modelo.", ex);
        }
    }

    static boolean looksLikeSimulatedFailure(String message) {
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase();
        return normalized.contains("/falha-ia")
                || normalized.contains("__falha_ia__")
                || normalized.contains("/ai-failure")
                || normalized.contains("__ai_failure__");
    }

    public static class AiUnavailableException extends RuntimeException {
        public AiUnavailableException(String message) {
            super(message);
        }

        public AiUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
