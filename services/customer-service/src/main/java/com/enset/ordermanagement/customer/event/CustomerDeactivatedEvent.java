package com.enset.ordermanagement.customer.event;

import java.time.Instant;
import java.util.UUID;

public record CustomerDeactivatedEvent(
        UUID eventId,
        Instant occurredAt,
        String customerId) implements CustomerDomainEvent {
}
