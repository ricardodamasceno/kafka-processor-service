package com.event.producer.adapter.messaging.purchase;

import java.time.Instant;
import java.util.UUID;

/**
 * What the purchase side reads from a decision. It declares only the fields it uses, and the decision is text, so
 * it does not depend on the classes of the fraud analysis; the JSON is the contract.
 */
record PurchaseDecisionMessage(UUID purchaseId, String decision, Integer attempts, Instant decidedAt) {
}
