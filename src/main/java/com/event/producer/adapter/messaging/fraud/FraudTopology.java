package com.event.producer.adapter.messaging.fraud;

import com.event.producer.adapter.messaging.JsonMessageCodec;
import com.event.producer.adapter.messaging.MessagingProperties;
import com.event.producer.domain.fraud.CardAttempts;
import com.event.producer.domain.fraud.FraudRules;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Branched;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.state.Stores;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import tools.jackson.databind.json.JsonMapper;

/**
 * The stream of the fraud analysis: purchase attempts go in, a processor keeps the recent attempts of each card in
 * a state store, and a decision for each purchase goes out. A message that cannot be analysed goes to the dead
 * letter queue instead. Spring starts the stream with the settings of {@code spring.kafka.streams}.
 */
@Configuration
@EnableKafkaStreams
class FraudTopology {

    @Autowired
    void define(StreamsBuilder builder, MessagingProperties messaging, FraudProperties fraud,
                JsonMessageCodec codec, JsonMapper jsonMapper) {
        // A local store (RocksDB) that Kafka Streams copies to a changelog topic, to rebuild it after a failure
        builder.addStateStore(Stores.keyValueStoreBuilder(
                Stores.persistentKeyValueStore(CardAttemptsProcessor.STORE),
                Serdes.String(),
                cardAttemptsSerde(jsonMapper)));

        // Built here so that limits that make no sense stop the application at startup
        FraudRules rules = new FraudRules(fraud.reviewAbove(), fraud.blockAbove());

        PurchaseAttemptReader reader = new PurchaseAttemptReader(codec);
        Produced<String, String> asText = Produced.with(Serdes.String(), Serdes.String());

        KStream<String, String> purchases = builder.stream(
                messaging.topics().purchasesCreate(), Consumed.with(Serdes.String(), Serdes.String()));

        // Each message takes one of the two paths: the first branch that matches, or the default one
        purchases.split()
                .branch((cardToken, payload) -> reader.read(cardToken, payload).isEmpty(),
                        Branched.withConsumer(invalid -> invalid
                                .processValues(DeadLetterHeadersProcessor::new)
                                .to(messaging.topics().purchasesCreateDlq(), asText)))
                .defaultBranch(Branched.withConsumer(valid -> valid
                        .process(() -> new CardAttemptsProcessor(codec, reader, fraud.window(), rules),
                                CardAttemptsProcessor.STORE)
                        .to(messaging.topics().purchasesDecision(), asText)));
    }

    /** How the value of the store is written, both on disk and in the changelog: JSON. */
    static Serde<CardAttempts> cardAttemptsSerde(JsonMapper jsonMapper) {
        return Serdes.serdeFrom(
                (topic, attempts) -> attempts == null ? null : jsonMapper.writeValueAsBytes(attempts),
                (topic, bytes) -> bytes == null ? null : jsonMapper.readValue(bytes, CardAttempts.class));
    }
}
