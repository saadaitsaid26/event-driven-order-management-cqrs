package com.enset.ordermanagement.order.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderAbandonedEvent(
        UUID eventId,
        Instant occurredAt,
        String orderId,
        String customerId,
        BigDecimal totalAmount,
        String currency,
        String reason) implements OrderDomainEvent {
}
