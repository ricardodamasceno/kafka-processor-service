package com.event.producer.adapter.messaging.fraud;

import java.time.Instant;
import java.util.UUID;

/**
 * What the fraud analysis reads from a purchase message. It declares only the fields it uses; the card token is
 * the message key.
 */
record PurchaseAttemptMessage(UUID purchaseId, Instant occurredAt) {
}
