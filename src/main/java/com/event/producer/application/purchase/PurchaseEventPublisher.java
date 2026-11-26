package com.event.producer.application.purchase;

import com.event.producer.domain.purchase.Purchase;

/**
 * Outbound port: how the application announces a purchase attempt.
 * The Kafka implementation lives in {@code adapter.messaging.purchase}.
 */
public interface PurchaseEventPublisher {

    /**
     * Announces the attempt. Returns only after the broker has acknowledged it; throws
     * {@link com.event.producer.application.shared.PublishFailedException} otherwise.
     */
    void publish(Purchase purchase);
}
