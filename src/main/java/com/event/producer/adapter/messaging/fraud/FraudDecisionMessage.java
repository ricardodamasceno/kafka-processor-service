package com.event.producer.adapter.messaging.fraud;

import com.event.producer.domain.fraud.FraudDecision;

import java.time.Instant;
import java.util.UUID;

/**
 * The JSON shape of a decision: the contract of {@code payments-purchases-decision}. It carries no card token.
 *
 * @param attempts      how many attempts of the card were in the window, which explains the decision
 * @param windowMinutes the length of that window
 */
record FraudDecisionMessage(UUID purchaseId, FraudDecision decision, int attempts, long windowMinutes,
                            Instant decidedAt) {
}
