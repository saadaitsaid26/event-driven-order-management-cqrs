#!/bin/sh
# Create the integration topics used by the application.
# Safe to run repeatedly; existing topics are left untouched.
set -eu

BOOTSTRAP="${KAFKA_BOOTSTRAP:-kafka:9092}"

create_topic() {
  topic="$1"
  partitions="$2"
  /opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP" \
    --create --if-not-exists --topic "$topic" \
    --partitions "$partitions" --replication-factor 1
}

create_topic order.events.v1 3
create_topic analytics.order-windows.v1 1
create_topic order.events.v1.dlq 1

/opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP" --list
