package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WebhookReceiptRepository extends JpaRepository<WebhookReceiptEntity, UUID> {

    Optional<WebhookReceiptEntity> findByProviderAndExternalId(String provider, String externalId);
}
