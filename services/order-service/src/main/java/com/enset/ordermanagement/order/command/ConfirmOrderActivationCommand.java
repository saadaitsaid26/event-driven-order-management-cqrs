package com.enset.ordermanagement.order.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record ConfirmOrderActivationCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String orderId) implements OrderCommand {
}
