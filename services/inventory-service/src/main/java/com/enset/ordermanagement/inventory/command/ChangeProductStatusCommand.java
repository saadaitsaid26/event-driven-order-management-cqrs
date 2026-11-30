package com.enset.ordermanagement.inventory.command;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.UUID;

public record ChangeProductStatusCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String productId,
        ProductStatus status) implements InventoryCommand {
}
