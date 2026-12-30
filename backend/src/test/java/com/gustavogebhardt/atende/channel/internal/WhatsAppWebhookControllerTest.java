package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.conversation.InboxResult;
import com.gustavogebhardt.atende.conversation.InboxService;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.GlobalExceptionHandler;
import com.gustavogebhardt.atende.shared.Hashes;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WhatsAppWebhookControllerTest {

    private static final String URL = "/api/webhooks/whatsapp";

    private final List<String> received = new ArrayList<>();
    private final InboxService inbox = message -> {
        if (message.body().equals("inaceitável")) {
            throw ApiException.badRequest("A mensagem é longa demais.");
        }
        received.add(message.body());
        return new InboxResult(null, false, null);
    };

    @Test
    void oneRejectedMessageDoesNotBlockTheRestOfTheBatch() throws Exception {
        String body = """
                {"entry":[{"changes":[{"value":{"messages":[
                  {"type":"text","from":"5511970000001","id":"a","text":{"body":"inaceitável"}},
                  {"type":"text","from":"5511970000001","id":"b","text":{"body":"válida"}}
                ]}}]}]}
                """;

        webhook("token", "secret").perform(signed(body, "secret")).andExpect(status().isOk());

        assertThat(received).containsExactly("válida");
    }

    @Test
    void rejectsUnsignedCallsEvenWithoutAConfiguredSecret() throws Exception {
        webhook("token", "secret").perform(post(URL).content("{}")).andExpect(status().isUnauthorized());
        webhook("token", "secret").perform(signed("{}", "other")).andExpect(status().isUnauthorized());
        webhook("token", "").perform(post(URL).content("{}").header("X-Hub-Signature-256", "sha256="))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verifiesTheSubscriptionAndEchoesTheChallengeAsPlainText() throws Exception {
        webhook("token", "secret").perform(get(URL).accept(MediaType.TEXT_HTML, MediaType.ALL)
                        .param("hub.mode", "subscribe").param("hub.verify_token", "token")
                        .param("hub.challenge", "<b>1</b>"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("<b>1</b>"));
        webhook("", "secret").perform(get(URL)
                        .param("hub.mode", "subscribe").param("hub.verify_token", "").param("hub.challenge", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicSimulatorExistsOnlyWhileWhatsAppIsOff() {
        ApplicationContextRunner context = new ApplicationContextRunner()
                .withBean(InboxService.class, () -> inbox)
                .withBean(ConversationQueryService.class, () -> mock(ConversationQueryService.class))
                .withUserConfiguration(SimulatorController.class);

        context.run(app -> assertThat(app).hasSingleBean(SimulatorController.class));
        context.withPropertyValues("atende.whatsapp.enabled=true")
                .run(app -> assertThat(app).doesNotHaveBean(SimulatorController.class));
    }

    private MockMvc webhook(String verifyToken, String appSecret) {
        return MockMvcBuilders.standaloneSetup(new WhatsAppWebhookController(
                        true, verifyToken, appSecret, inbox, JsonMapper.builder().build()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static RequestBuilder signed(String body, String secret) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        return post(URL).contentType(MediaType.APPLICATION_JSON).content(bytes)
                .header("X-Hub-Signature-256", "sha256=" + Hashes.hmacSha256Hex(secret, bytes));
    }
}
