package com.enset.ordermanagement.order.command;

import com.enset.ordermanagement.order.domain.OrderLine;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String orderId,
        String customerId,
        String customerName,
        LocalDate orderDate,
        LocalDate deliveryDate,
        String deliveryAddress,
        List<OrderLine> lines) implements OrderCommand {
}
