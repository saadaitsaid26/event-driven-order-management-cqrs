package com.enset.ordermanagement.inventory.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record AdjustStockCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String productId,
        int delta,
        String reason) implements InventoryCommand {
}
