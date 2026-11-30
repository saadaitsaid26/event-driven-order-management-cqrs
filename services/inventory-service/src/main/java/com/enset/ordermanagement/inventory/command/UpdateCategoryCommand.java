package com.enset.ordermanagement.inventory.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record UpdateCategoryCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String categoryId,
        String name,
        String description) implements InventoryCommand {
}
