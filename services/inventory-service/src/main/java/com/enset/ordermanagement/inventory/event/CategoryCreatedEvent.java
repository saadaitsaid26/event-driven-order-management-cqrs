package com.enset.ordermanagement.inventory.event;

import java.time.Instant;
import java.util.UUID;

public record CategoryCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        String categoryId,
        String name,
        String description) implements InventoryDomainEvent {
}
