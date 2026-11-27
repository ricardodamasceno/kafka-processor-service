package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import com.event.producer.application.purchase.PurchaseService;
import com.event.producer.domain.purchase.PurchaseStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Reads the decisions of the fraud analysis and stores each one in its purchase. Only the first decision counts, so
 * a repeated or a second, different decision changes nothing. This is where the purchase would continue: there is no
 * payment yet, so it only logs what would happen.
 * <p>
 * It reads only committed messages, because the analysis writes them in transactions. A failure is retried and then
 * goes to the dead letter queue; a message that cannot be understood goes there without retries.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PurchaseDecisionConsumer {

    private final JsonMessageCodec codec;
    private final PurchaseService purchaseService;

    @KafkaListener(topics = "${app.messaging.topics.purchases-decision}", groupId = "purchase-decision-handler",
            properties = "isolation.level=read_committed")
    void onMessage(String payload) {
        PurchaseDecisionMessage message = codec.fromJson(payload, PurchaseDecisionMessage.class);
        if (message == null || message.purchaseId() == null || message.decision() == null
                || message.attempts() == null || message.decidedAt() == null) {
            throw new InvalidMessageException("Incomplete decision", null);
        }
        PurchaseStatus decision = switch (message.decision()) {
            case "APPROVED" -> PurchaseStatus.APPROVED;
            case "REVIEW" -> PurchaseStatus.REVIEW;
            case "BLOCKED" -> PurchaseStatus.BLOCKED;
            default -> throw new InvalidMessageException("Unknown decision for purchase " + message.purchaseId(), null);
        };

        if (!purchaseService.applyDecision(message.purchaseId(), decision, message.attempts(), message.decidedAt())) {
            log.info("Decision {} ignored: purchase {} is not pending", decision, message.purchaseId());
            return;
        }
        String nextStep = switch (decision) {
            case APPROVED -> "proceed to payment";
            case REVIEW -> "hold for manual review";
            default -> "refuse the purchase";
        };
        log.info("Purchase {} {}: {}", message.purchaseId(), decision, nextStep);
    }
}
