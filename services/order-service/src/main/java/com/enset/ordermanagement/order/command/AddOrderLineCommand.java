package com.enset.ordermanagement.order.command;

import com.enset.ordermanagement.order.domain.OrderLine;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record AddOrderLineCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String orderId,
        OrderLine line) implements OrderCommand {
}
