package com.enset.ordermanagement.contracts.inventory;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Emitted when previously reserved stock is released during compensation.
 */
public record StockReleasedEvent(
        UUID eventId,
        Instant occurredAt,
        String reservationId,
        String orderId,
        String productId,
        int quantity,
        int remainingStock
) implements Serializable {
}
