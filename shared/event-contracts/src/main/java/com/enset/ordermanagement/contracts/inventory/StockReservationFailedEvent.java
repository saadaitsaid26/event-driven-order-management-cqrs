package com.enset.ordermanagement.contracts.inventory;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Emitted when stock cannot be reserved (insufficient stock or product unavailable).
 */
public record StockReservationFailedEvent(
        UUID eventId,
        Instant occurredAt,
        String reservationId,
        String orderId,
        String productId,
        String reason
) implements Serializable {
}
