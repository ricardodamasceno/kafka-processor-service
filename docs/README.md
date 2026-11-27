# Documentation

Convention: a `docs/` folder at the project root, with architecture decisions recorded as ADRs (Architecture Decision Records, Michael Nygard format) in `docs/adr/`.

## Index

- [Architecture](architecture.md): Clean Architecture layers, packages and request flow.
- [Local Kafka cluster](kafka-cluster-local.md): how to start and use the environment in `docker/`.
- [Database and migrations](database.md): local PostgreSQL and Flyway (manual migrations).
- [Change data capture with Debezium](debezium.md): Kafka Connect and Debezium publishing the changes of selected tables to `<table>-cdc-events` topics.
- [Redis](redis.md): the local Redis and its web interface, the client dependency, the connection settings and the cache of user status.
- [Kafka cluster experiments](kafka-experiments.md): hands-on guide covering keys, consumer groups, failures, `acks` and replay.

## Architecture decisions (ADRs)

- [0001. Local Kafka cluster with 3 brokers in KRaft mode](adr/0001-local-kafka-cluster-kraft-3-brokers.md)
- [0002. Asynchronous creation with Kafka](adr/0002-asynchronous-creation-with-kafka.md) (superseded by 0005)
- [0003. Outbox with change data capture (Debezium)](adr/0003-outbox-with-debezium-cdc.md) (superseded by 0004)
- [0004. Change data capture per table with Debezium](adr/0004-cdc-per-table-with-debezium.md)
- [0005. Create transactions as PENDING and react to their change events](adr/0005-pending-transactions-and-cdc-events.md)
- [0006. Translate row changes into transaction events](adr/0006-translate-changes-into-transaction-events.md)
- [0007. Cache the status of users in Redis](adr/0007-cache-the-status-of-users-in-redis.md)
- [0008. Validate transactions in a consumer of the created events](adr/0008-validate-transactions-in-a-consumer-of-created-events.md)
- [0009. Record movements in a consumer of the update events](adr/0009-record-movements-in-a-consumer-of-the-update-events.md)
- [0010. A notification context reads the transaction outcomes](adr/0010-notification-context-reads-the-transaction-outcomes.md)
- [0011. Publish purchase attempts directly to Kafka](adr/0011-publish-purchase-attempts-directly-to-kafka.md) (superseded by 0015)
- [0012. Count the attempts of each card with Kafka Streams](adr/0012-count-card-attempts-with-kafka-streams.md)
- [0013. Publish a decision for each purchase](adr/0013-publish-a-decision-for-each-purchase.md)
- [0014. Send invalid purchase messages to the dead letter queue](adr/0014-send-invalid-purchases-to-the-dead-letter-queue.md)
- [0015. Save purchases and keep the first decision](adr/0015-save-purchases-and-keep-the-first-decision.md)
- [0016. Send to review the purchases without a decision](adr/0016-review-purchases-without-a-decision.md)

## Rules

- ADRs are numbered sequentially (`NNNN-title-in-kebab-case.md`) and are never deleted. A superseded decision gets the status `Superseded by NNNN`.
- Each ADR has: Status, Context, Decision and Consequences.
- Usage guides (how to run, how to operate) live in the root of `docs/`, in files named after their subject.
- Everything in the project (documentation, code comments, scripts, file names) is written in English.
