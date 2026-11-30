package com.enset.ordermanagement.order.event;

import com.enset.ordermanagement.order.domain.OrderLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        String orderId,
        String customerId,
        String customerName,
        LocalDate orderDate,
        LocalDate deliveryDate,
        String deliveryAddress,
        List<OrderLine> lines,
        BigDecimal totalAmount,
        String currency) implements OrderDomainEvent {
}
