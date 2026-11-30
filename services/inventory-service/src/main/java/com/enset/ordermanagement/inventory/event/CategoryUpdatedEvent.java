package com.enset.ordermanagement.inventory.event;

import java.time.Instant;
import java.util.UUID;

public record CategoryUpdatedEvent(
        UUID eventId,
        Instant occurredAt,
        String categoryId,
        String name,
        String description) implements InventoryDomainEvent {
}
