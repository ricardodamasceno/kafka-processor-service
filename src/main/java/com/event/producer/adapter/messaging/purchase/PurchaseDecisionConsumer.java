package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Reads the decisions of the fraud analysis. This is where the purchase would continue: pay it, refuse it or send
 * it to review. There is no purchase table or payment yet, so it only logs what would happen.
 * <p>
 * It reads only committed messages, because the analysis writes them in transactions. A message that cannot be
 * understood goes to the dead letter queue without retries.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PurchaseDecisionConsumer {

    private final JsonMessageCodec codec;

    @KafkaListener(topics = "${app.messaging.topics.purchases-decision}", groupId = "purchase-decision-handler",
            properties = "isolation.level=read_committed")
    void onMessage(String payload) {
        PurchaseDecisionMessage message = codec.fromJson(payload, PurchaseDecisionMessage.class);
        if (message == null || message.purchaseId() == null || message.decision() == null) {
            throw new InvalidMessageException("Decision without a purchase id or a decision", null);
        }
        String nextStep = switch (message.decision()) {
            case "APPROVED" -> "proceed to payment";
            case "REVIEW" -> "hold for manual review";
            case "BLOCKED" -> "refuse the purchase";
            default -> throw new InvalidMessageException("Unknown decision for purchase " + message.purchaseId(), null);
        };
        log.info("Purchase {} {}: {}", message.purchaseId(), message.decision(), nextStep);
    }
}
