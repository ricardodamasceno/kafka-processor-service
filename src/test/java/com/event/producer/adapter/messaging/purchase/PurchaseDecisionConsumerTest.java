package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseDecisionConsumerTest {

    private final PurchaseDecisionConsumer consumer =
            new PurchaseDecisionConsumer(new JsonMessageCodec(JsonMapper.builder().build()));

    private static String decision(String value) {
        return "{\"purchaseId\":\"" + UUID.randomUUID() + "\",\"decision\":\"" + value + "\",\"attempts\":1}";
    }

    @Test
    void theThreeDecisionsAreAccepted() {
        for (String value : List.of("APPROVED", "REVIEW", "BLOCKED")) {
            assertDoesNotThrow(() -> consumer.onMessage(decision(value)));
        }
    }

    @Test
    void aMessageThatCannotBeUnderstoodIsRefused() {
        for (String payload : List.of("not json", "null", "{}", decision("MAYBE"))) {
            assertThrows(InvalidMessageException.class, () -> consumer.onMessage(payload));
        }
    }
}
