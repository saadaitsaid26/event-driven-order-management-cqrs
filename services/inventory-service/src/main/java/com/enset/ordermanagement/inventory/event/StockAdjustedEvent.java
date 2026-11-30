package com.enset.ordermanagement.inventory.event;

import com.enset.ordermanagement.inventory.domain.ProductStatus;

import java.time.Instant;
import java.util.UUID;

public record StockAdjustedEvent(
        UUID eventId,
        Instant occurredAt,
        String productId,
        int delta,
        int newStock,
        ProductStatus newStatus,
        String reason) implements InventoryDomainEvent {
}
