package com.event.producer.adapter.messaging.fraud;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

/** Says whether a message of the purchase topic can be analysed, and reads it. */
@RequiredArgsConstructor
class PurchaseAttemptReader {

    private final JsonMessageCodec codec;

    /**
     * @return the attempt, or empty when the message has no card token as key, is not the expected JSON, or lacks the
     * purchase id or the time
     */
    Optional<PurchaseAttemptMessage> read(String cardToken, String payload) {
        if (cardToken == null || payload == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(codec.fromJson(payload, PurchaseAttemptMessage.class))
                    .filter(message -> message.purchaseId() != null && message.occurredAt() != null);
        } catch (InvalidMessageException e) {
            return Optional.empty();
        }
    }
}
