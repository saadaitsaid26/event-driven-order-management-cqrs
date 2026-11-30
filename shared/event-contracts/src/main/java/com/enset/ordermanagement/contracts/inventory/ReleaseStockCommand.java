package com.enset.ordermanagement.contracts.inventory;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

/**
 * Distributed compensating Axon command sent when an order activation fails partially.
 */
public record ReleaseStockCommand(
        UUID eventId,
        Instant occurredAt,
        String reservationId,
        String orderId,
        @TargetAggregateIdentifier String productId,
        int quantity
) {
}
