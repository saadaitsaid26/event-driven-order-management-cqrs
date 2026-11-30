package com.enset.ordermanagement.inventory.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record UpdateProductCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String productId,
        String categoryId,
        String name,
        BigDecimal price) implements InventoryCommand {
}
