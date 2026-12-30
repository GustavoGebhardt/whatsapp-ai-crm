package com.gustavogebhardt.atende.conversation;

import com.gustavogebhardt.atende.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ConversationActionsIntegrationTest extends AbstractIntegrationTest {

    private static final String RAFAEL = "22222222-2222-2222-2222-222222222222";

    @Autowired
    InboxService inbox;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void longHumanReplyIsStoredInFullAndPreviewed() throws Exception {
        UUID id = write("+5511960000001", "Oi");
        act(id, "takeover");
        String reply = "a".repeat(1000);

        mockMvc.perform(post("/api/conversations/{id}/messages", id).with(rafael())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"" + reply + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[-1].body").value(reply))
                .andExpect(jsonPath("$.conversation.lastMessagePreview").value("a".repeat(277) + "..."));
    }

    @Test
    void acceptsTheLongestMessageWhatsAppDelivers() {
        UUID id = write("+5511960000008", "a".repeat(4096));

        assertThat(statusOf(id)).isEqualTo("OPEN");
    }

    @Test
    void returningAStuckConversationGivesTheAiAFreshStart() throws Exception {
        String phone = "+5511960000002";
        UUID id = write(phone, "Oi");
        for (int turn = 2; turn <= 6; turn++) {
            write(phone, "Oi de novo");
        }
        assertThat(statusOf(id)).isEqualTo("WAITING_HUMAN");
        assertThat(stageOf(id)).isEqualTo("HANDOFF");

        act(id, "takeover");
        act(id, "release");
        assertThat(stageOf(id)).isEqualTo("QUALIFYING");

        write(phone, "Oi, voltei");
        assertThat(statusOf(id)).isEqualTo("OPEN");
    }

    @Test
    void waitingTimeStartsAtTheHandoffAndSurvivesNewMessages() throws Exception {
        String phone = "+5511960000009";
        UUID id = write(phone, "Oi");
        for (int turn = 2; turn <= 6; turn++) {
            write(phone, "Oi de novo");
        }
        Object since = waitingSinceOf(id);
        assertThat(since).isNotNull();

        write(phone, "Alguém aí?");
        assertThat(waitingSinceOf(id)).isEqualTo(since);
        mockMvc.perform(get("/api/conversations").param("status", "WAITING_HUMAN").with(rafael()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lastCustomerMessage").value("Alguém aí?"))
                .andExpect(jsonPath("$[0].waitingSince").isNotEmpty());

        act(id, "takeover");
        assertThat(waitingSinceOf(id)).isNull();
    }

    @Test
    void leadFollowsEveryMoveBetweenAiAndPeople() throws Exception {
        UUID id = write("+5511960000003", "Quero um projeto");
        mockMvc.perform(post("/api/conversations/{id}/assign", id).with(rafael())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"agentId\":\"" + RAFAEL + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversation.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.lead.stage").value("HANDOFF"));
        assertThat(handoffsOf(id)).isEqualTo(1);

        act(id, "release");
        assertThat(stageOf(id)).isEqualTo("QUALIFYING");

        act(id, "takeover");
        assertThat(stageOf(id)).isEqualTo("HANDOFF");
        assertThat(handoffsOf(id)).isEqualTo(1);
    }

    @Test
    void aResolvedConversationStaysClosedOnceTheCustomerStartedAnother() throws Exception {
        String phone = "+5511960000004";
        UUID resolved = write(phone, "Oi");
        act(resolved, "resolve");
        UUID current = write(phone, "Oi, mais uma coisa");
        assertThat(current).isNotEqualTo(resolved);

        for (String action : new String[]{"takeover", "release", "reopen"}) {
            mockMvc.perform(post("/api/conversations/{id}/" + action, resolved).with(rafael()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CONFLICT"));
        }
        assertThat(statusOf(resolved)).isEqualTo("RESOLVED");
    }

    @Test
    void closingByMistakeCanBeUndone() throws Exception {
        UUID id = write("+5511960000010", "Oi");
        act(id, "resolve");
        act(id, "reopen");
        assertThat(statusOf(id)).isEqualTo("ASSIGNED");

        mockMvc.perform(post("/api/conversations/{id}/reopen", id).with(rafael())).andExpect(status().isConflict());
    }

    @Test
    void askingForAPersonJoinsTheQueueAtOnce() {
        UUID id = write("+5511960000011", "Quero falar com uma pessoa");

        assertThat(statusOf(id)).isEqualTo("WAITING_HUMAN");
        assertThat(jdbc.queryForObject("select reason from handoff_records where conversation_id = ?", String.class, id))
                .isEqualTo("REQUESTED");
    }

    @Test
    void openingAConversationClearsTheUnreadCount() throws Exception {
        UUID id = write("+5511960000005", "Oi");
        mockMvc.perform(get("/api/conversations/{id}", id).with(rafael()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversation.unreadCount").value(0));
        mockMvc.perform(get("/api/conversations/{id}", UUID.randomUUID()).with(rafael()))
                .andExpect(status().isNotFound());
    }

    @Test
    void movingALeadBackUnqualifiesIt() throws Exception {
        UUID id = write("+5511960000006", "Oi");
        UUID leadId = jdbc.queryForObject("select id from leads where conversation_id = ?", UUID.class, id);
        moveLead(leadId, "QUALIFIED", true);
        moveLead(leadId, "LOST", true);
        moveLead(leadId, "QUALIFYING", false);
    }

    @Test
    void repeatedHandoffsCountOnceInTheRate() throws Exception {
        UUID id = write("+5511960000007", "Oi");
        int extra = 200;
        for (int i = 0; i < extra; i++) {
            jdbc.update("""
                    insert into handoff_records (id, conversation_id, reason, adapter, created_at)
                    values (?, ?, 'QUALIFIED', 'simulated', now())
                    """, UUID.randomUUID(), id);
        }
        try {
            mockMvc.perform(get("/api/dashboard/kpis").with(rafael()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.handoffRatePercent").value(lessThanOrEqualTo(100.0)))
                    .andExpect(jsonPath("$.conversations").value(jdbc.queryForObject(
                            "select count(*) from conversations", Integer.class)))
                    .andExpect(jsonPath("$.volumeByDay.length()").value(7))
                    .andExpect(jsonPath("$.volumeByDay[6].conversations").value(jdbc.queryForObject("""
                            select count(*) from conversations
                            where (created_at at time zone 'America/Sao_Paulo')::date
                                = (now() at time zone 'America/Sao_Paulo')::date
                            """, Integer.class)));
        } finally {
            jdbc.update("delete from handoff_records where conversation_id = ?", id);
        }
    }

    @Test
    void clientMistakesAreNotServerErrors() throws Exception {
        mockMvc.perform(get("/api/conversations").param("status", "NOPE").with(rafael()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/conversations/not-a-uuid").with(rafael()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(get("/api/nothing-here").with(rafael()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(delete("/api/leads").with(rafael()))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/api/simulator/thread"))
                .andExpect(status().isBadRequest());
    }

    private void moveLead(UUID leadId, String stage, boolean qualified) throws Exception {
        mockMvc.perform(patch("/api/leads/{id}/stage", leadId).with(rafael())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stage\":\"" + stage + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value(stage))
                .andExpect(jsonPath("$.qualified").value(qualified));
    }

    private void act(UUID id, String action) throws Exception {
        mockMvc.perform(post("/api/conversations/{id}/" + action, id).with(rafael())).andExpect(status().isOk());
    }

    private UUID write(String phone, String body) {
        return inbox.receive(new InboundMessage("simulator", phone, "Cliente", body, null, false)).conversationId();
    }

    private Object waitingSinceOf(UUID id) {
        return jdbc.queryForMap("select waiting_since from conversations where id = ?", id).get("waiting_since");
    }

    private String statusOf(UUID id) {
        return jdbc.queryForObject("select status from conversations where id = ?", String.class, id);
    }

    private String stageOf(UUID id) {
        return jdbc.queryForObject("select stage from leads where conversation_id = ?", String.class, id);
    }

    private long handoffsOf(UUID id) {
        return jdbc.queryForObject("select count(*) from handoff_records where conversation_id = ?", Long.class, id);
    }

    private static RequestPostProcessor rafael() {
        return jwt().jwt(token -> token.subject(RAFAEL)
                .claim("email", "agente@atende.demo").claim("name", "Rafael Nunes").claim("role", "AGENT"));
    }
}
