package com.enset.ordermanagement.inventory.command;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateProductCommand(
        UUID eventId,
        Instant occurredAt,
        @TargetAggregateIdentifier String productId,
        String categoryId,
        String name,
        BigDecimal price,
        int stockQuantity,
        ProductStatus status) implements InventoryCommand {
}
