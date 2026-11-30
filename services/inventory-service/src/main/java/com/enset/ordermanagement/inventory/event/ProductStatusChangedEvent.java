package com.enset.ordermanagement.inventory.event;

import com.enset.ordermanagement.inventory.domain.ProductStatus;

import java.time.Instant;
import java.util.UUID;

public record ProductStatusChangedEvent(
        UUID eventId,
        Instant occurredAt,
        String productId,
        ProductStatus previousStatus,
        ProductStatus newStatus) implements InventoryDomainEvent {
}
