package com.enset.ordermanagement.contracts;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Versioned order integration event published on {@link KafkaTopics#ORDER_EVENTS}.
 *
 * <p>The envelope deliberately carries its own metadata so that consumers do not
 * depend on Axon or on Kafka headers. {@code eventType} discriminates the event,
 * {@code eventId} is the idempotency key and {@code occurredAt} is the event-time
 * used by the Kafka Streams windowing topology.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderIntegrationEvent(
        UUID eventId,
        String eventType,
        int schemaVersion,
        String aggregateId,
        Instant occurredAt,
        String customerId,
        String status,
        BigDecimal totalAmount,
        String currency,
        List<OrderLinePayload> lines,
        String reason
) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public boolean isOrderCreated() {
        return OrderEventTypes.ORDER_CREATED.equals(eventType);
    }
}
