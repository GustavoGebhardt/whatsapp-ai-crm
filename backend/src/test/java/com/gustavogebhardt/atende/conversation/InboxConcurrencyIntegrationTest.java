package com.gustavogebhardt.atende.conversation;

import com.gustavogebhardt.atende.AbstractIntegrationTest;
import com.gustavogebhardt.atende.agent.QualificationAgent;
import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.handoff.CrmHandoffPort;
import com.gustavogebhardt.atende.handoff.HandoffResult;
import com.gustavogebhardt.atende.shared.OutboundMessenger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class InboxConcurrencyIntegrationTest extends AbstractIntegrationTest {

    private static final String RAFAEL = "22222222-2222-2222-2222-222222222222";

    @Autowired
    InboxService inbox;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    QualificationAgent agent;

    @MockitoBean
    OutboundMessenger messenger;

    @MockitoBean
    CrmHandoffPort crm;

    @BeforeEach
    void aiAnswersAtOnce() {
        when(agent.qualify(any())).thenReturn(answer("Resposta"));
        when(crm.handoff(any())).thenReturn(new HandoffResult("simulated", "ref"));
    }

    @Test
    void concurrentDeliveriesOfOneMessageAreProcessedOnce() throws Exception {
        String phone = "+5511970000001";
        List<InboxResult> results = together(6, i -> () -> inbox.receive(message(phone, "Oi", "same-id")));

        assertThat(results).filteredOn(result -> !result.duplicate()).hasSize(1);
        assertThat(results).filteredOn(InboxResult::duplicate).hasSize(5);
        assertThat(results).extracting(InboxResult::conversationId).doesNotContainNull().containsOnly(
                results.getFirst().conversationId());
        assertThat(inboundCount(phone)).isEqualTo(1);
        verify(messenger).sendText(phone, "Resposta");
    }

    @Test
    void firstMessagesArrivingTogetherShareOneConversation() throws Exception {
        String phone = "+5511970000002";
        List<InboxResult> results = together(6, i -> () -> inbox.receive(message(phone, "Oi " + i, "first-" + i)));

        assertThat(results).extracting(InboxResult::conversationId).containsOnly(results.getFirst().conversationId());
        assertThat(inboundCount(phone)).isEqualTo(6);
        assertThat(conversation(phone).get("unread_count")).isEqualTo(6);
    }

    @Test
    void aiStaysSilentWhenAPersonTakesOverWhileItIsThinking() throws Exception {
        String phone = "+5511970000003";
        inbox.receive(message(phone, "Olá", "takeover-0"));
        CountDownLatch thinking = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        when(agent.qualify(any())).thenAnswer(call -> {
            thinking.countDown();
            finish.await(10, TimeUnit.SECONDS);
            return answer("Resposta atrasada");
        });

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<InboxResult> pending = executor.submit(() -> inbox.receive(message(phone, "Oi", "takeover-1")));
            try {
                assertThat(thinking.await(10, TimeUnit.SECONDS)).isTrue();
                Map<String, Object> open = conversation(phone);
                mockMvc.perform(post("/api/conversations/{id}/takeover", open.get("id")).with(rafael()))
                        .andExpect(status().isOk());
            } finally {
                finish.countDown();
            }
            assertThat(pending.get(10, TimeUnit.SECONDS).reply()).isNull();
        }

        verify(messenger, never()).sendText(phone, "Resposta atrasada");
        assertThat(conversation(phone)).containsEntry("status", "ASSIGNED").containsEntry("ai_paused", true);
    }

    @Test
    void answersOnlyTheLatestMessageWhenTheCustomerWritesAgain() throws Exception {
        String phone = "+5511970000004";
        CountDownLatch thinking = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        when(agent.qualify(any())).thenAnswer(call -> {
            String latest = call.<QualificationRequest>getArgument(0).latestMessage();
            if (latest.equals("Quero um orçamento")) {
                thinking.countDown();
                finish.await(10, TimeUnit.SECONDS);
            }
            return answer("Sobre: " + latest);
        });

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<InboxResult> first = executor.submit(
                    () -> inbox.receive(message(phone, "Quero um orçamento", "burst-1")));
            InboxResult second;
            try {
                assertThat(thinking.await(10, TimeUnit.SECONDS)).isTrue();
                second = inbox.receive(message(phone, "É para a sala", "burst-2"));
            } finally {
                finish.countDown();
            }
            assertThat(second.reply()).isEqualTo("Sobre: É para a sala");
            assertThat(first.get(10, TimeUnit.SECONDS).reply()).isNull();
        }

        verify(messenger).sendText(phone, "Sobre: É para a sala");
        verify(messenger, never()).sendText(phone, "Sobre: Quero um orçamento");
    }

    @Test
    void externalCallsRunOutsideAnyTransaction() throws Exception {
        List<String> insideTransaction = new CopyOnWriteArrayList<>();
        when(agent.qualify(any())).thenAnswer(call -> {
            recordTransaction(insideTransaction, "ai");
            return new QualificationResult("COMPRA", "R$ 20 mil", "URGENTE", 95, "Resumo", "Resposta", true, false, "LLM");
        });
        doAnswer(call -> {
            recordTransaction(insideTransaction, "whatsapp");
            return null;
        }).when(messenger).sendText(anyString(), anyString());
        when(crm.handoff(any())).thenAnswer(call -> {
            recordTransaction(insideTransaction, "crm");
            return new HandoffResult("simulated", "ref");
        });

        String phone = "+5511970000005";
        UUID id = inbox.receive(message(phone, "Quero comprar", "tx-1")).conversationId();
        assertThat(conversation(phone)).containsEntry("status", "WAITING_HUMAN");
        mockMvc.perform(post("/api/conversations/{id}/takeover", id).with(rafael())).andExpect(status().isOk());
        mockMvc.perform(post("/api/conversations/{id}/messages", id).with(rafael())
                        .contentType("application/json").content("{\"body\":\"Oi, sou o Rafael\"}"))
                .andExpect(status().isOk());

        String manual = "+5511970000006";
        when(agent.qualify(any())).thenReturn(answer("Resposta"));
        UUID other = inbox.receive(message(manual, "Oi", "tx-2")).conversationId();
        mockMvc.perform(post("/api/conversations/{id}/takeover", other).with(rafael())).andExpect(status().isOk());

        verify(crm, times(2)).handoff(any());
        verify(messenger).sendText(phone, "Oi, sou o Rafael");
        assertThat(insideTransaction).isEmpty();
    }

    @Test
    void blankProviderIdsAreNotTreatedAsTheSameMessage() {
        String phone = "+5511970000007";
        inbox.receive(message(phone, "Oi", ""));
        inbox.receive(message(phone, "Tudo bem?", ""));

        assertThat(inboundCount(phone)).isEqualTo(2);
    }

    private static void recordTransaction(List<String> calls, String name) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            calls.add(name);
        }
    }

    private static RequestPostProcessor rafael() {
        return jwt().jwt(token -> token.subject(RAFAEL)
                .claim("email", "agente@atende.demo").claim("name", "Rafael Nunes").claim("role", "AGENT"));
    }

    private static QualificationResult answer(String reply) {
        return new QualificationResult(null, null, null, 12, "Resumo", reply, false, false, "LLM");
    }

    private static InboundMessage message(String phone, String body, String id) {
        return new InboundMessage("whatsapp", phone, "Cliente", body, id, false);
    }

    private Map<String, Object> conversation(String phone) {
        return jdbc.queryForMap("select * from conversations where customer_phone = ?", phone);
    }

    private long inboundCount(String phone) {
        return jdbc.queryForObject("""
                select count(*) from messages m join conversations c on c.id = m.conversation_id
                where c.customer_phone = ? and m.direction = 'IN'
                """, Long.class, phone);
    }

    private static <T> List<T> together(int threads, IntFunction<Callable<T>> task) throws Exception {
        CyclicBarrier start = new CyclicBarrier(threads);
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<T> call = task.apply(i);
                futures.add(executor.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return call.call();
                }));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        }
    }
}
