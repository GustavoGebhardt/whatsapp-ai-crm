package com.gustavogebhardt.atende;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CoreFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JsonMapper jsonMapper;

    @Test
    void loginSimulatorQualificationAndDashboard() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@atende.demo","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@atende.demo","password":"AtendeDemo!2026"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = jsonMapper.readTree(login.getResponse().getContentAsString()).path("token").asString();

        mockMvc.perform(get("/api/conversations"))
                .andExpect(status().isUnauthorized());

        String phone = "+5511999000111";
        mockMvc.perform(post("/api/simulator/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","name":"Visitante Demo","body":"Quero um orçamento para a sala","clientMessageId":"e2e-1","forceAiFailure":false}
                                """.formatted(phone)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").isNotEmpty());

        mockMvc.perform(post("/api/simulator/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","name":"Visitante Demo","body":"Quero um orçamento para a sala","clientMessageId":"e2e-1","forceAiFailure":false}
                                """.formatted(phone)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));

        mockMvc.perform(post("/api/simulator/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","name":"Visitante Demo","body":"Meu orçamento é até R$ 9 mil","clientMessageId":"e2e-2"}
                                """.formatted(phone)))
                .andExpect(status().isOk());

        MvcResult last = mockMvc.perform(post("/api/simulator/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","name":"Visitante Demo","body":"Preciso resolver ainda este mês","clientMessageId":"e2e-3"}
                                """.formatted(phone)))
                .andExpect(status().isOk())
                .andReturn();

        String conversationId = jsonMapper.readTree(last.getResponse().getContentAsString())
                .path("conversationId").asString();

        mockMvc.perform(get("/api/conversations/" + conversationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lead.intent").value("ORCAMENTO"))
                .andExpect(jsonPath("$.lead.qualified").value(true))
                .andExpect(jsonPath("$.lead.score").value(org.hamcrest.Matchers.lessThan(100)))
                .andExpect(jsonPath("$.conversation.status").value("WAITING_HUMAN"));

        mockMvc.perform(get("/api/simulator/thread").param("phone", phone))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lead.intent").value("ORCAMENTO"))
                .andExpect(jsonPath("$.lead.summary").isNotEmpty());

        mockMvc.perform(get("/api/dashboard/kpis")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversations").isNumber())
                .andExpect(jsonPath("$.handoffRatePercent").isNumber())
                .andExpect(jsonPath("$.volumeByDay.length()").value(7));

        mockMvc.perform(post("/api/conversations/" + conversationId + "/takeover")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversation.aiPaused").value(true))
                .andExpect(jsonPath("$.conversation.status").value("ASSIGNED"));
    }

    @Test
    void simulatedAiFailureFallsBackAndHandsOff() throws Exception {
        String phone = "+5511999000222";
        MvcResult result = mockMvc.perform(post("/api/simulator/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","name":"Falha Demo","body":"Oi, preciso de suporte","clientMessageId":"fail-1","forceAiFailure":true}
                                """.formatted(phone)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.path("reply").asString()).contains("atendente humano");

        String token = loginAgent();
        mockMvc.perform(get("/api/conversations/" + body.path("conversationId").asString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lead.qualificationSource").value("FALLBACK"))
                .andExpect(jsonPath("$.lead.qualified").value(false))
                .andExpect(jsonPath("$.conversation.status").value("WAITING_HUMAN"));
    }

    @Test
    void agentCannotChangeSettings() throws Exception {
        String token = loginAgent();
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/settings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"businessName":"X","greeting":"Oi","qualificationThreshold":70,"maxAiTurns":6,"aiTimeoutMs":8000,"aiMaxRetries":2,"handoffOnAiFailure":true}
                                """))
                .andExpect(status().isForbidden());
    }

    private String loginAgent() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"agente@atende.demo","password":"AtendeDemo!2026"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        return jsonMapper.readTree(login.getResponse().getContentAsString()).path("token").asString();
    }
}
