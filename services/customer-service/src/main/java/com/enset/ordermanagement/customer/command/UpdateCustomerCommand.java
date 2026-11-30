package com.enset.ordermanagement.customer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record UpdateCustomerCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String customerId,
        String name,
        String address,
        String email,
        String phone) implements CustomerCommand {
}
