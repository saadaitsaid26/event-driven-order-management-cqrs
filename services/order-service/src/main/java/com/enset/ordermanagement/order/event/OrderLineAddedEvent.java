package com.enset.ordermanagement.order.event;

import com.enset.ordermanagement.order.domain.OrderLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderLineAddedEvent(
        UUID eventId,
        Instant occurredAt,
        String orderId,
        OrderLine line,
        BigDecimal updatedTotalAmount,
        int updatedLineCount) implements OrderDomainEvent {
}
