package com.enset.ordermanagement.order.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record AbandonOrderCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String orderId,
        String reason,
        boolean compensation) implements OrderCommand {
}
