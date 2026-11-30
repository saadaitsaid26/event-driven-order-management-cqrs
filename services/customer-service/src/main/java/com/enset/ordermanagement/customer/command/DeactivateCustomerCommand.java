package com.enset.ordermanagement.customer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record DeactivateCustomerCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String customerId) implements CustomerCommand {
}
