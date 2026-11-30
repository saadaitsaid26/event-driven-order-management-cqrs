package com.enset.ordermanagement.customer.event;

import java.time.Instant;
import java.util.UUID;

public record CustomerCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        String customerId,
        String name,
        String address,
        String email,
        String phone) implements CustomerDomainEvent {
}
