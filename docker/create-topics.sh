#!/bin/sh
# Creates the project topics. Idempotent (--if-not-exists).
set -e

BOOTSTRAP="${BOOTSTRAP_SERVERS:-kafka-1:9092,kafka-2:9092,kafka-3:9092}"
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"

# name:partitions:replication
TOPICS="
transactions-cdc-events:6:3
transactions-cdc-events-dlq:3:3
movements-cdc-events:6:3
movements-cdc-events-dlq:3:3
purchases-cdc-events:6:3
purchases-cdc-events-dlq:3:3
payments-transactions-create:6:3
payments-transactions-create-dlq:3:3
payments-transactions-update:6:3
payments-transactions-update-dlq:3:3
payments-purchases-create:6:3
payments-purchases-create-dlq:3:3
payments-purchases-decision:6:3
payments-purchases-decision-dlq:3:3
"

for entry in $TOPICS; do
  name=$(echo "$entry" | cut -d: -f1)
  partitions=$(echo "$entry" | cut -d: -f2)
  replication=$(echo "$entry" | cut -d: -f3)
  echo "Creating topic $name (partitions=$partitions, replication=$replication)"
  "$KAFKA_TOPICS" --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
    --topic "$name" --partitions "$partitions" --replication-factor "$replication"
done

echo "Existing topics:"
"$KAFKA_TOPICS" --bootstrap-server "$BOOTSTRAP" --list
