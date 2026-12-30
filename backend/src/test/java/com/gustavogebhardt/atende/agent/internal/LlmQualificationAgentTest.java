package com.gustavogebhardt.atende.agent.internal;

import com.gustavogebhardt.atende.agent.QualificationAgent;
import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Runs the real OpenAI client from application.yml against a local HTTP server. */
class LlmQualificationAgentTest {

    private static final QualificationRequest REQUEST =
            new QualificationRequest("Ana", "Quero um orçamento", List.of("CUSTOMER: Quero um orçamento"), false);

    private final List<String> paths = new CopyOnWriteArrayList<>();
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private volatile int responseStatus = 200;
    private volatile String budget = "R$ 9 mil";
    private HttpServer server;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            paths.add(exchange.getRequestURI().getPath());
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = completion().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void callsTheConfiguredModelAndFitsTheAnswerToTheLeadColumns() {
        budget = "o cliente comentou que depende do projeto, mas imagina algo ".repeat(3);

        context().run(app -> {
            QualificationResult result = app.getBean(QualificationAgent.class).qualify(REQUEST);

            assertThat(result.source()).isEqualTo("LLM");
            assertThat(result.reply()).isEqualTo("Qual o prazo?");
            assertThat(result.budget()).hasSizeLessThanOrEqualTo(80);
            assertThat(paths).containsExactly("/v1/chat/completions");
            assertThat(bodies.getFirst()).contains("test-model");
        });
    }

    @Test
    void retriesAsConfiguredInSettingsAndThenFallsBack() {
        responseStatus = 500;

        context().run(app -> {
            QualificationResult result = app.getBean(QualificationAgent.class).qualify(REQUEST);

            assertThat(result.source()).isEqualTo("FALLBACK");
            assertThat(result.reply()).contains("atendente humano");
            assertThat(paths).hasSize(3);
        });
    }

    private ApplicationContextRunner context() {
        AgentSettingsService settings = mock(AgentSettingsService.class);
        when(settings.current()).thenReturn(
                new AgentSettings("Ateliê Lume", "Olá!", 70, 6, 8000, 2, true, Instant.now()));
        return new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(
                        ToolCallingAutoConfiguration.class,
                        OpenAiChatAutoConfiguration.class,
                        ChatClientAutoConfiguration.class))
                .withBean(AgentSettingsService.class, () -> settings)
                .withUserConfiguration(
                        DemoQualificationAgent.class,
                        LlmQualificationAgent.class,
                        ResilientQualificationAgent.class)
                .withPropertyValues(
                        "atende.ai.provider=openai",
                        "SPRING_AI_MODEL_CHAT=openai",
                        "OPENAI_API_KEY=test-key",
                        "OPENAI_BASE_URL=http://localhost:" + server.getAddress().getPort(),
                        "OPENAI_MODEL=test-model");
    }

    private String completion() {
        String answer = """
                {"intent":"ORCAMENTO","budget":"%s","timeline":null,"score":40,"summary":"Resumo",\
                "reply":"Qual o prazo?","complete":false}""".formatted(budget);
        return """
                {"id":"1","object":"chat.completion","created":1767000000,"model":"test-model","choices":[
                {"index":0,"finish_reason":"stop","message":{"role":"assistant","content":"%s"}}]}
                """.formatted(answer.replace("\"", "\\\""));
    }
}
