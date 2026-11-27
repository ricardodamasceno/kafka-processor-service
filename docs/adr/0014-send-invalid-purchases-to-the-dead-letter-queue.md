# 0014. Send invalid purchase messages to the dead letter queue

- Status: Accepted
- Date: 2026-11-27

## Context

The fraud analysis skipped, with a warning, a purchase message it could not understand ([ADR 0012](0012-count-card-attempts-with-kafka-streams.md)). The message was lost for the analysis. The error handler of the `@KafkaListener` classes does not apply to Kafka Streams.

## Decision

- The topology splits the stream. A message without a key, that is not the expected JSON, or that lacks the purchase id or the time goes to `payments-purchases-create-dlq`; the others go to the analysis.
- The key and the value are kept as they arrived. The headers `dlq-original-topic`, `dlq-original-partition` and `dlq-original-offset` say where the message came from.
- There are no retries: reading the same text again cannot work.
- With `exactly_once_v2`, the write to the dead letter queue is committed together with the consumed offset.
- An unexpected exception in the analysis, such as a failure of the state store, still stops the stream.

Alternatives considered:

- **A deserialization or processing exception handler of Kafka Streams.** It would catch more failures, but it hides the rule in configuration, and sending every unexpected error to the dead letter queue would drain the topic while the cause remains.

## Consequences

- Nothing reads the dead letter queue: there is no alert and no reprocessing, and the purchase gets no decision.
- The dead letter queue can hold card tokens, or whatever a faulty producer sent, so it needs at least the protection of the source topic.
- A valid message is parsed twice, once to choose the path and once in the analysis.
- A message replayed from the dead letter queue much later may be outside the window.
