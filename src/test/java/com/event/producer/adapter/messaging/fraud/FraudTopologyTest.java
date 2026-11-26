package com.event.producer.adapter.messaging.fraud;

import com.event.producer.adapter.messaging.JsonMessageCodec;
import com.event.producer.adapter.messaging.MessagingProperties;
import com.event.producer.domain.fraud.CardAttempts;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.state.KeyValueStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Runs the real topology and state store in memory, without a Kafka cluster. */
class FraudTopologyTest {

    private static final Instant START = Instant.parse("2026-11-26T10:00:00Z");

    @TempDir
    Path stateDir;

    private TopologyTestDriver driver;
    private TestInputTopic<String, String> purchases;
    private KeyValueStore<String, CardAttempts> store;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        MessagingProperties messaging = new MessagingProperties(Duration.ofSeconds(5),
                new MessagingProperties.Retry(3, Duration.ofSeconds(1)),
                new MessagingProperties.Topics("cdc", "cdc-dlq", "create", "create-dlq", "update", "update-dlq",
                        "purchases"));
        StreamsBuilder builder = new StreamsBuilder();
        new FraudTopology().define(builder, messaging, new FraudProperties(Duration.ofMinutes(10)),
                new JsonMessageCodec(jsonMapper), jsonMapper);

        Properties config = new Properties();
        config.put(StreamsConfig.APPLICATION_ID_CONFIG, "fraud-test");
        config.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "unused:9092");
        config.put(StreamsConfig.STATE_DIR_CONFIG, stateDir.toString());
        driver = new TopologyTestDriver(builder.build(), config);
        purchases = driver.createInputTopic("purchases", new StringSerializer(), new StringSerializer());
        store = driver.getKeyValueStore(CardAttemptsProcessor.STORE);
    }

    @AfterEach
    void tearDown() {
        driver.close();
    }

    private void purchase(String cardToken, int minute) {
        Instant time = START.plus(Duration.ofMinutes(minute));
        purchases.pipeInput(cardToken,
                "{\"purchaseId\":\"" + UUID.randomUUID() + "\",\"occurredAt\":\"" + time + "\",\"amount\":10}",
                time);
    }

    @Test
    void eachCardHasItsOwnCount() {
        purchase("tok_abc", 0);
        purchase("tok_xyz", 1);
        purchase("tok_abc", 2);

        assertEquals(2, store.get("tok_abc").count());
        assertEquals(1, store.get("tok_xyz").count());
    }

    @Test
    void oldAttemptsLeaveTheWindow() {
        purchase("tok_abc", 0);
        purchase("tok_abc", 5);
        purchase("tok_abc", 12);

        assertEquals(2, store.get("tok_abc").count());
    }

    @Test
    void anInactiveCardIsRemovedFromTheStore() {
        purchase("tok_abc", 0);
        purchase("tok_xyz", 20);

        assertNull(store.get("tok_abc"));
    }

    @Test
    void aMessageThatCannotBeUnderstoodDoesNotStopTheStream() {
        purchases.pipeInput("tok_abc", "not json");
        purchases.pipeInput("tok_abc", "{}");
        purchase("tok_abc", 0);

        assertEquals(1, store.get("tok_abc").count());
    }
}
