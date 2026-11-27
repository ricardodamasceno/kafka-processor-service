# 0011. Publish purchase attempts directly to Kafka

- Status: Superseded by [0015](0015-save-purchases-and-keep-the-first-decision.md)
- Date: 2026-11-26

## Context

A study of fraud analysis with streaming needs a flow of purchase attempts. The analysis will count the recent attempts of each card.

Transactions are saved in the database first, and their events come from change data capture ([ADR 0005](0005-pending-transactions-and-cdc-events.md)). Purchases have no table yet.

## Decision

- `POST /purchases` publishes the attempt to `payments-purchases-create` and answers `202` with the purchase id, only after the broker acknowledged the message. If it cannot publish, it answers `503`.
- The message key is the card token, so the attempts of one card stay in order in one partition.
- The time of the attempt is set by the server.
- The card is identified only by a token (`tok_...`).

Alternatives considered:

- **Save a `purchases` table and publish with change data capture**, as transactions do. It keeps the state of each purchase and gives a reliable event for it, but needs a migration, a connector change and a translator before anything can be analysed. It is the expected next step once a purchase has a status to keep.

## Consequences

- Nothing is stored besides the topic: a purchase cannot be queried and has no status.
- When a table is added, publishing from the request would be a dual write, so this decision has to be revisited then.
- A client that retries after a timeout creates a second attempt with another id, which counts twice in the analysis. There is no idempotency key.
- The user is not checked to exist, and the endpoint has no authentication.
