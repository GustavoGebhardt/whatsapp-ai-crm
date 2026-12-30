package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface WebhookReceiptRepository extends JpaRepository<WebhookReceiptEntity, UUID> {

    /**
     * Claims a provider message id. Returns 0 when it was already claimed. A concurrent delivery of
     * the same id waits here until the first one commits, then sees the conflict.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into webhook_receipts (id, provider, external_id, payload_hash, received_at)
            values (:id, :provider, :externalId, :payloadHash, :receivedAt)
            on conflict (provider, external_id) do nothing
            """)
    int claim(UUID id, String provider, String externalId, String payloadHash, Instant receivedAt);
}
