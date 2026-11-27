# 0013. Publish a decision for each purchase

- Status: Accepted
- Date: 2026-11-27

## Context

The fraud analysis counts the recent attempts of each card ([ADR 0012](0012-count-card-attempts-with-kafka-streams.md)). The purchase needs an answer: pay it, refuse it, or look at it.

## Decision

- The processor applies `FraudRules` to the count, which includes the current attempt: up to `app.fraud.review-above` (3) is `APPROVED`, above it is `REVIEW`, and above `app.fraud.block-above` (5) is `BLOCKED`.
- The decision goes to `payments-purchases-decision`, keyed by purchase id, with the count and the window that explain it, and without the card token. With `exactly_once_v2`, the decision, the state change and the consumed offset are committed together.
- `PurchaseDecisionConsumer` (group `purchase-decision-handler`) reads only committed decisions. It logs the next step; there is no payment or purchase table yet.
- A decision that cannot be understood goes to `payments-purchases-decision-dlq`.

Alternatives considered:

- **Answer in the request**, calling the analysis synchronously. Simpler for the client, but the state lives in the stream, partitioned by card.

## Consequences

- The client of `POST /purchases` cannot learn the decision: nothing stores it.
- A purchase message that the analysis skips gets no decision, and nothing times it out.
- Transactions cover Kafka only. A consumer that acts on a decision, such as a payment, still has to be idempotent.
- A purchase published twice is counted once, but gets two decisions, and the second can differ if more attempts arrived in between. The consumer will need to keep the first one.
- An attempt that arrives later than the window is not counted in its own decision.
