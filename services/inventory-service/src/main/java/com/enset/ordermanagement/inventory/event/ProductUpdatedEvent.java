package com.enset.ordermanagement.inventory.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductUpdatedEvent(
        UUID eventId,
        Instant occurredAt,
        String productId,
        String categoryId,
        String name,
        BigDecimal price) implements InventoryDomainEvent {
}
