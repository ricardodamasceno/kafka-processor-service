# 0012. Count the attempts of each card with Kafka Streams

- Status: Accepted
- Date: 2026-11-26

## Context

The fraud analysis needs to know, as each purchase arrives, how many attempts the same card made recently.

## Decision

- A Kafka Streams application (`fraud-analysis`) reads `payments-purchases-create`, inside this service, in `adapter.messaging.fraud`.
- A key-value state store, `card-attempts`, keeps for each card token the time of each recent purchase id. The window (`app.fraud.window`, 10 minutes) ends at the most recent attempt of the card.
- The processor adds the attempt, drops the old ones and counts. The rule about the window is in the domain (`CardAttempts`).
- Every minute of stream time, cards without an attempt in the window are deleted.
- Processing is `exactly_once_v2`.
- A message that cannot be understood is logged and skipped.

Alternatives considered:

- **Windowed aggregation of the Streams DSL.** Less code, but fixed or hopping windows only approximate "the last 10 minutes" of each attempt, and a repeated purchase would count twice.
- **A sorted set per card in Redis.** Simpler to run, and enough for this single rule. The stream was chosen to study stateful processing.

## Consequences

- The analysis only counts and logs; it makes no decision yet.
- Skipped messages are lost for the analysis: nothing sends them to the dead letter queue yet.
- The internal topic `fraud-analysis-card-attempts-changelog` is created by Kafka Streams. It holds card tokens, so it needs the same protection as the purchase topic.
- The cleanup reads the whole store, and does not run while no message arrives.
- A card with a very large number of attempts makes a large value, rewritten at every attempt.
- The application now depends on Kafka at startup for the stream, and the source topic has to exist.
