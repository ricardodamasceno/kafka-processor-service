package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import com.event.producer.application.purchase.PurchaseService;
import com.event.producer.domain.purchase.PurchaseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PurchaseDecisionConsumerTest {

    private static final Instant DECIDED_AT = Instant.parse("2026-11-27T12:00:00Z");

    @Mock
    private PurchaseService service;

    private PurchaseDecisionConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new PurchaseDecisionConsumer(new JsonMessageCodec(JsonMapper.builder().build()), service);
    }

    private static String decision(UUID purchaseId, String value) {
        return "{\"purchaseId\":\"" + purchaseId + "\",\"decision\":\"" + value
                + "\",\"attempts\":4,\"decidedAt\":\"" + DECIDED_AT + "\"}";
    }

    @Test
    void theDecisionIsAppliedToItsPurchase() {
        UUID purchaseId = UUID.randomUUID();

        consumer.onMessage(decision(purchaseId, "REVIEW"));

        verify(service).applyDecision(purchaseId, PurchaseStatus.REVIEW, 4, DECIDED_AT);
    }

    @Test
    void aDecisionThatIsNotAppliedIsNotAFailure() {
        assertDoesNotThrow(() -> consumer.onMessage(decision(UUID.randomUUID(), "APPROVED")));
    }

    @Test
    void aMessageThatCannotBeUnderstoodIsRefused() {
        for (String payload : List.of("not json", "null", "{}", decision(UUID.randomUUID(), "MAYBE"),
                decision(UUID.randomUUID(), "PENDING"))) {
            assertThrows(InvalidMessageException.class, () -> consumer.onMessage(payload));
        }
        verifyNoInteractions(service);
    }
}
