package com.enset.ordermanagement.inventory.domain;

import com.enset.ordermanagement.contracts.inventory.ReleaseStockCommand;
import com.enset.ordermanagement.contracts.inventory.ReserveStockCommand;
import com.enset.ordermanagement.contracts.inventory.StockReleasedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservationFailedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservedEvent;
import com.enset.ordermanagement.inventory.command.AdjustStockCommand;
import com.enset.ordermanagement.inventory.command.ChangeProductStatusCommand;
import com.enset.ordermanagement.inventory.command.CreateProductCommand;
import com.enset.ordermanagement.inventory.command.UpdateProductCommand;
import com.enset.ordermanagement.inventory.event.ProductCreatedEvent;
import com.enset.ordermanagement.inventory.event.ProductStatusChangedEvent;
import com.enset.ordermanagement.inventory.event.ProductUpdatedEvent;
import com.enset.ordermanagement.inventory.event.StockAdjustedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Event-sourced product aggregate. Enforces pricing, stock and lifecycle invariants
 * and performs atomic stock reservations for the order activation saga.
 */
@Aggregate
public class ProductAggregate {

    @AggregateIdentifier
    private String productId;
    private String categoryId;
    private String name;
    private BigDecimal price;
    private int stockQuantity;
    private ProductStatus status;
    private final Set<String> reservedReservationIds = new HashSet<>();

    protected ProductAggregate() {
    }

    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        String productId = InventoryValidation.requiredText(command.productId(), "Product ID");
        String categoryId = InventoryValidation.requiredText(command.categoryId(), "Category ID");
        String name = InventoryValidation.requiredText(command.name(), "Product name");
        BigDecimal price = InventoryValidation.positivePrice(command.price());
        int stockQuantity = InventoryValidation.nonNegativeStock(command.stockQuantity());
        ProductStatus initialStatus = command.status() != null
                ? command.status()
                : (stockQuantity > 0 ? ProductStatus.AVAILABLE : ProductStatus.OUT_OF_STOCK);

        if (initialStatus == ProductStatus.AVAILABLE && stockQuantity == 0) {
            throw new IllegalArgumentException("Available product must have positive stock");
        }
        if (initialStatus == ProductStatus.OUT_OF_STOCK && stockQuantity > 0) {
            throw new IllegalArgumentException("Product with positive stock cannot start as OUT_OF_STOCK");
        }

        apply(new ProductCreatedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                productId,
                categoryId,
                name,
                price,
                stockQuantity,
                initialStatus));
    }

    @CommandHandler
    public void handle(UpdateProductCommand command) {
        ensureNotDiscontinued();
        String categoryId = InventoryValidation.requiredText(command.categoryId(), "Category ID");
        String name = InventoryValidation.requiredText(command.name(), "Product name");
        BigDecimal price = InventoryValidation.positivePrice(command.price());

        apply(new ProductUpdatedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                productId,
                categoryId,
                name,
                price));
    }

    @CommandHandler
    public void handle(AdjustStockCommand command) {
        ensureNotDiscontinued();
        if (command.delta() == 0) {
            throw new IllegalArgumentException("Stock adjustment delta must be non-zero");
        }
        int newStock = stockQuantity + command.delta();
        if (newStock < 0) {
            throw new IllegalArgumentException("Insufficient stock for adjustment");
        }
        String reason = InventoryValidation.requiredText(command.reason(), "Adjustment reason");
        ProductStatus nextStatus = resolveStatusForStock(status, newStock);

        apply(new StockAdjustedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                productId,
                command.delta(),
                newStock,
                nextStatus,
                reason));
    }

    @CommandHandler
    public void handle(ChangeProductStatusCommand command) {
        if (command.status() == null) {
            throw new IllegalArgumentException("Product status is required");
        }
        if (status == ProductStatus.DISCONTINUED && command.status() != ProductStatus.DISCONTINUED) {
            throw new IllegalStateException("Discontinued product cannot be reactivated");
        }
        if (command.status() == ProductStatus.AVAILABLE && stockQuantity == 0) {
            throw new IllegalStateException("Cannot mark product AVAILABLE with zero stock");
        }
        if (command.status() == ProductStatus.OUT_OF_STOCK && stockQuantity > 0) {
            throw new IllegalStateException("Cannot mark product OUT_OF_STOCK while stock is positive");
        }
        if (command.status() == status) {
            throw new IllegalStateException("Product is already in status " + status);
        }

        apply(new ProductStatusChangedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                productId,
                status,
                command.status()));
    }

    @CommandHandler
    public void handle(ReserveStockCommand command) {
        UUID eventId = InventoryValidation.eventId(command.eventId());
        Instant occurredAt = InventoryValidation.occurredAt(command.occurredAt());
        String reservationId = InventoryValidation.requiredText(command.reservationId(), "Reservation ID");

        if (reservedReservationIds.contains(reservationId)) {
            return;
        }
        if (command.quantity() <= 0) {
            apply(new StockReservationFailedEvent(
                    eventId, occurredAt, reservationId, command.orderId(), productId,
                    "Requested reservation quantity must be positive"));
            return;
        }
        if (status != ProductStatus.AVAILABLE) {
            apply(new StockReservationFailedEvent(
                    eventId, occurredAt, reservationId, command.orderId(), productId,
                    "Product is not available (status=" + status + ")"));
            return;
        }
        if (stockQuantity < command.quantity()) {
            apply(new StockReservationFailedEvent(
                    eventId, occurredAt, reservationId, command.orderId(), productId,
                    "Insufficient stock: requested " + command.quantity() + ", available " + stockQuantity));
            return;
        }

        int remaining = stockQuantity - command.quantity();
        apply(new StockReservedEvent(
                eventId, occurredAt, reservationId, command.orderId(), productId,
                command.quantity(), remaining));
    }

    @CommandHandler
    public void handle(ReleaseStockCommand command) {
        String reservationId = InventoryValidation.requiredText(command.reservationId(), "Reservation ID");
        if (!reservedReservationIds.contains(reservationId)) {
            return;
        }
        int quantity = Math.max(0, command.quantity());
        int remaining = stockQuantity + quantity;
        apply(new StockReleasedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                reservationId,
                command.orderId(),
                productId,
                quantity,
                remaining));
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        this.productId = event.productId();
        this.categoryId = event.categoryId();
        this.name = event.name();
        this.price = event.price();
        this.stockQuantity = event.stockQuantity();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(ProductUpdatedEvent event) {
        this.categoryId = event.categoryId();
        this.name = event.name();
        this.price = event.price();
    }

    @EventSourcingHandler
    public void on(StockAdjustedEvent event) {
        this.stockQuantity = event.newStock();
        this.status = event.newStatus();
    }

    @EventSourcingHandler
    public void on(ProductStatusChangedEvent event) {
        this.status = event.newStatus();
    }

    @EventSourcingHandler
    public void on(StockReservedEvent event) {
        this.reservedReservationIds.add(event.reservationId());
        this.stockQuantity = event.remainingStock();
        this.status = resolveStatusForStock(this.status, this.stockQuantity);
    }

    @EventSourcingHandler
    public void on(StockReleasedEvent event) {
        this.reservedReservationIds.remove(event.reservationId());
        this.stockQuantity = event.remainingStock();
        this.status = resolveStatusForStock(this.status, this.stockQuantity);
    }

    private void ensureNotDiscontinued() {
        if (status == ProductStatus.DISCONTINUED) {
            throw new IllegalStateException("Product " + productId + " is discontinued");
        }
    }

    private ProductStatus resolveStatusForStock(ProductStatus current, int newStock) {
        if (newStock == 0 && current == ProductStatus.AVAILABLE) {
            return ProductStatus.OUT_OF_STOCK;
        }
        if (newStock > 0 && current == ProductStatus.OUT_OF_STOCK) {
            return ProductStatus.AVAILABLE;
        }
        return current;
    }
}
