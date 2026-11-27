package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.KafkaMessageSender;
import com.event.producer.adapter.messaging.MessagingProperties;
import com.event.producer.domain.purchase.Purchase;
import com.event.producer.domain.purchase.PurchaseStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PurchaseKafkaPublisherTest {

    @Mock
    private KafkaMessageSender sender;

    @Test
    void theAttemptGoesToThePurchaseTopicKeyedByTheCardToken() {
        MessagingProperties properties = new MessagingProperties(Duration.ofSeconds(5),
                new MessagingProperties.Retry(3, Duration.ofSeconds(1)),
                new MessagingProperties.Topics("cdc", "cdc-dlq", "create", "create-dlq", "update", "update-dlq",
                        "purchases", "decisions", "decisions-dlq", "purchases-dlq", "purchases-cdc", "purchases-cdc-dlq"));
        Purchase purchase = new Purchase(UUID.randomUUID(), UUID.randomUUID(), "tok_abc", new BigDecimal("10.00"),
                Instant.parse("2026-11-26T12:00:00Z"), PurchaseStatus.PENDING);

        new PurchaseKafkaPublisher(sender, properties).publish(purchase);

        verify(sender).send("purchases", "tok_abc", new PurchaseMessage(purchase.id(), purchase.userId(), "tok_abc",
                purchase.amount(), purchase.occurredAt()));
    }
}
