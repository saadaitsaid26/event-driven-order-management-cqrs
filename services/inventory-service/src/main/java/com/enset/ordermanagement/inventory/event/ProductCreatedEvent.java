package com.enset.ordermanagement.inventory.event;

import com.enset.ordermanagement.inventory.domain.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        String productId,
        String categoryId,
        String name,
        BigDecimal price,
        int stockQuantity,
        ProductStatus status) implements InventoryDomainEvent {
}
