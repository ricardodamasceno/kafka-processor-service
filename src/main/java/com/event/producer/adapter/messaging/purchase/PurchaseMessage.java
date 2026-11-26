package com.event.producer.adapter.messaging.purchase;

import com.event.producer.domain.purchase.Purchase;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The JSON shape of a purchase attempt on Kafka: the contract of {@code payments-purchases-create}.
 *
 * @param purchaseId identifies the attempt, so a consumer can ignore a duplicate
 */
public record PurchaseMessage(UUID purchaseId, UUID userId, String cardToken, BigDecimal amount, Instant occurredAt) {

    static PurchaseMessage from(Purchase purchase) {
        return new PurchaseMessage(purchase.id(), purchase.userId(), purchase.cardToken(), purchase.amount(),
                purchase.occurredAt());
    }
}
