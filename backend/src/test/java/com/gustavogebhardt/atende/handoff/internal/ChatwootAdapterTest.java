package com.gustavogebhardt.atende.handoff.internal;

import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffResult;
import com.gustavogebhardt.atende.shared.GlobalExceptionHandler;
import com.gustavogebhardt.atende.shared.Hashes;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatwootAdapterTest {

    private static final String API = "https://chatwoot.test/api/v1/accounts/7";
    private static final HandoffCommand COMMAND =
            new HandoffCommand(UUID.randomUUID(), "Ana", "5511970000001", "QUALIFIED", "Resumo");

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer chatwoot = MockRestServiceServer.bindTo(builder).build();
    private final ChatwootHandoffAdapter adapter =
            new ChatwootHandoffAdapter(builder, "https://chatwoot.test", "token", "7", "3");

    @Test
    void opensTheConversationForTheContactItCreated() {
        chatwoot.expect(requestTo(API + "/contacts"))
                .andExpect(jsonPath("$.phone_number").value("+5511970000001"))
                .andRespond(withSuccess("""
                        {"payload":{"contact":{"id":42},"contact_inbox":{"source_id":"x"}}}
                        """, MediaType.APPLICATION_JSON));
        chatwoot.expect(requestTo(API + "/conversations"))
                .andExpect(jsonPath("$.contact_id").value(42))
                .andRespond(withSuccess("{\"id\":99}", MediaType.APPLICATION_JSON));

        assertThat(adapter.handoff(COMMAND)).isEqualTo(new HandoffResult("chatwoot", "99"));
        chatwoot.verify();
    }

    @Test
    void keepsTheHandoffLocalWhenChatwootFails() {
        chatwoot.expect(requestTo(API + "/contacts")).andRespond(withServerError());

        assertThat(adapter.handoff(COMMAND).adapter()).isEqualTo("chatwoot-degraded");
    }

    @Test
    void webhookAcceptsOnlyChatwootSignatures() throws Exception {
        String body = "{\"content\":\"Olá\"}";
        byte[] signed = ("1767000000." + body).getBytes(StandardCharsets.UTF_8);
        String signature = "sha256=" + Hashes.hmacSha256Hex("secret", signed);

        assertStatus("secret", body, "1767000000", signature, 200);
        assertStatus("secret", body, "1767000001", signature, 401);
        assertStatus("secret", body, null, null, 401);
        assertStatus("", body, null, null, 401);
    }

    private static void assertStatus(String secret, String body, String timestamp, String signature, int expected)
            throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ChatwootWebhookController(true, secret))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        var request = post("/api/webhooks/chatwoot").contentType(MediaType.APPLICATION_JSON)
                .content(body.getBytes(StandardCharsets.UTF_8));
        if (timestamp != null) {
            request.header("X-Chatwoot-Timestamp", timestamp).header("X-Chatwoot-Signature", signature);
        }
        mockMvc.perform(request).andExpect(status().is(expected));
    }
}
