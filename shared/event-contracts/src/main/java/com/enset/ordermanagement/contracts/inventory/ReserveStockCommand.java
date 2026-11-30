package com.enset.ordermanagement.contracts.inventory;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

/**
 * Distributed Axon command sent by OrderActivationSaga to reserve product stock.
 */
public record ReserveStockCommand(
        UUID eventId,
        Instant occurredAt,
        String reservationId,
        String orderId,
        @TargetAggregateIdentifier String productId,
        int quantity
) {
}
