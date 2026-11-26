package com.event.producer.adapter.messaging.purchase;

import com.event.producer.adapter.messaging.KafkaMessageSender;
import com.event.producer.adapter.messaging.MessagingProperties;
import com.event.producer.application.purchase.PurchaseEventPublisher;
import com.event.producer.domain.purchase.Purchase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Kafka implementation of the {@link PurchaseEventPublisher} port. The message key is the card token, so all the
 * attempts of one card go to the same partition and are read in order by a single consumer.
 */
@Component
@RequiredArgsConstructor
class PurchaseKafkaPublisher implements PurchaseEventPublisher {

    private final KafkaMessageSender sender;
    private final MessagingProperties properties;

    @Override
    public void publish(Purchase purchase) {
        sender.send(properties.topics().purchasesCreate(), purchase.cardToken(), PurchaseMessage.from(purchase));
    }
}
