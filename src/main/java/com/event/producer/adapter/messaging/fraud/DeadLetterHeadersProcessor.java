package com.event.producer.adapter.messaging.fraud;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;

import java.nio.charset.StandardCharsets;

/**
 * Writes down, in headers, where a rejected message came from, before it goes to the dead letter queue. The key and
 * the value are not changed. Neither is logged, because they hold data of the card.
 */
@Slf4j
class DeadLetterHeadersProcessor implements FixedKeyProcessor<String, String, String> {

    static final String ORIGINAL_TOPIC = "dlq-original-topic";
    static final String ORIGINAL_PARTITION = "dlq-original-partition";
    static final String ORIGINAL_OFFSET = "dlq-original-offset";

    private FixedKeyProcessorContext<String, String> context;

    @Override
    public void init(FixedKeyProcessorContext<String, String> context) {
        this.context = context;
    }

    @Override
    public void process(FixedKeyRecord<String, String> record) {
        Headers headers = new RecordHeaders(record.headers().toArray());
        context.recordMetadata().ifPresent(metadata -> {
            add(headers, ORIGINAL_TOPIC, metadata.topic());
            add(headers, ORIGINAL_PARTITION, String.valueOf(metadata.partition()));
            add(headers, ORIGINAL_OFFSET, String.valueOf(metadata.offset()));
            log.warn("Purchase message that cannot be analysed sent to the dead letter queue: partition {}, offset {}",
                    metadata.partition(), metadata.offset());
        });
        context.forward(record.withHeaders(headers));
    }

    private static void add(Headers headers, String name, String value) {
        headers.add(name, value.getBytes(StandardCharsets.UTF_8));
    }
}
