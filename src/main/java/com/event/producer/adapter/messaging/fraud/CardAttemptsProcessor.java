package com.event.producer.adapter.messaging.fraud;

import com.event.producer.adapter.messaging.InvalidMessageException;
import com.event.producer.adapter.messaging.JsonMessageCodec;
import com.event.producer.domain.fraud.CardAttempts;
import com.event.producer.domain.fraud.FraudDecision;
import com.event.producer.domain.fraud.FraudRules;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.processor.PunctuationType;
import org.apache.kafka.streams.processor.api.Processor;
import org.apache.kafka.streams.processor.api.ProcessorContext;
import org.apache.kafka.streams.processor.api.Record;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.KeyValueStore;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps, in the state store, the recent attempts of each card. As each attempt arrives it counts them, applies the
 * {@link FraudRules} and forwards the decision, keyed by purchase id.
 * <p>
 * Kafka Streams runs one instance per partition (task), with its own part of the store, and handles one message at
 * a time. So the read and the write below need no lock.
 * <p>
 * A message that cannot be understood is logged and skipped: letting the exception out would stop the stream.
 * The card token is never logged.
 */
@Slf4j
@RequiredArgsConstructor
class CardAttemptsProcessor implements Processor<String, String, String, String> {

    static final String STORE = "card-attempts";
    private static final Duration CLEANUP_INTERVAL = Duration.ofMinutes(1);

    private final JsonMessageCodec codec;
    private final Duration window;
    private final FraudRules rules;

    private ProcessorContext<String, String> context;
    private KeyValueStore<String, CardAttempts> store;

    @Override
    public void init(ProcessorContext<String, String> context) {
        this.context = context;
        this.store = context.getStateStore(STORE);
        // Stream time advances with the messages, so a replay of old messages is cleaned up the same way
        context.schedule(CLEANUP_INTERVAL, PunctuationType.STREAM_TIME,
                timestamp -> removeInactiveCards(Instant.ofEpochMilli(timestamp)));
    }

    @Override
    public void process(Record<String, String> record) {
        String cardToken = record.key();
        PurchaseAttemptMessage message = read(record.value());
        if (cardToken == null || message == null || message.purchaseId() == null || message.occurredAt() == null) {
            log.warn("Skipped a purchase message that cannot be analysed: {}", position());
            return;
        }

        CardAttempts current = store.get(cardToken);
        CardAttempts updated = (current == null ? CardAttempts.empty() : current)
                .add(message.purchaseId(), message.occurredAt(), window);
        store.put(cardToken, updated);

        FraudDecision decision = rules.decide(updated.count());
        FraudDecisionMessage result = new FraudDecisionMessage(message.purchaseId(), decision, updated.count(),
                window.toMinutes(), Instant.ofEpochMilli(context.currentSystemTimeMs()));
        context.forward(new Record<>(message.purchaseId().toString(), codec.toJson(result), record.timestamp()));

        log.info("Purchase {}: {} attempt(s) of this card in the last {} minutes, {} ({})",
                message.purchaseId(), updated.count(), window.toMinutes(), decision, position());
    }

    private PurchaseAttemptMessage read(String payload) {
        if (payload == null) {
            return null;
        }
        try {
            return codec.fromJson(payload, PurchaseAttemptMessage.class);
        } catch (InvalidMessageException e) {
            return null;
        }
    }

    /** Without this, a card that never buys again would stay in the store for ever. It reads the whole store. */
    private void removeInactiveCards(Instant now) {
        Instant windowStart = now.minus(window);
        List<String> inactive = new ArrayList<>();
        try (KeyValueIterator<String, CardAttempts> entries = store.all()) {
            while (entries.hasNext()) {
                KeyValue<String, CardAttempts> entry = entries.next();
                if (entry.value.allBefore(windowStart)) {
                    inactive.add(entry.key);
                }
            }
        }
        inactive.forEach(store::delete);
    }

    private String position() {
        return context.recordMetadata()
                .map(metadata -> "partition " + metadata.partition() + ", offset " + metadata.offset())
                .orElse("unknown position");
    }
}
