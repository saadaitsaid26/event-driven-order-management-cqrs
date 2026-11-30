package com.enset.ordermanagement.order.event;

import com.enset.ordermanagement.order.domain.OrderLine;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderActivationRequestedEvent(
        UUID eventId,
        Instant occurredAt,
        String orderId,
        List<OrderLine> lines) implements OrderDomainEvent {
}
