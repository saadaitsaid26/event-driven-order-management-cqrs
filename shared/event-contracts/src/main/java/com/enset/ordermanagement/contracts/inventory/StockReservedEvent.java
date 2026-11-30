package com.enset.ordermanagement.contracts.inventory;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Emitted when a product aggregate successfully reserves stock for an order line.
 */
public record StockReservedEvent(
        UUID eventId,
        Instant occurredAt,
        String reservationId,
        String orderId,
        String productId,
        int quantity,
        int remainingStock
) implements Serializable {
}
