package com.event.producer.application.purchase;

import com.event.producer.domain.purchase.Purchase;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;

/** The operations on purchases. */
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseEventPublisher publisher;
    private final Clock clock;

    /**
     * Accepts a purchase attempt and sends it to the fraud analysis. The time is the server's: the analysis counts
     * attempts in a time window, so a client must not be able to choose it.
     */
    public Purchase request(UUID userId, String cardToken, BigDecimal amount) {
        Purchase purchase = new Purchase(UUID.randomUUID(), userId, cardToken, amount, clock.instant());
        publisher.publish(purchase);
        return purchase;
    }
}
