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
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

class ProductAggregateTest {

    private static final String PRODUCT_ID = "prod-1";
    private static final String CATEGORY_ID = "cat-1";
    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant OCCURRED_AT = Instant.parse("2026-02-01T09:00:00Z");

    private AggregateTestFixture<ProductAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(ProductAggregate.class);
    }

    @Test
    void createsAvailableProduct() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(
                        EVENT_ID, OCCURRED_AT, PRODUCT_ID, CATEGORY_ID,
                        "Laptop Pro", new BigDecimal("1299.90"), 10, null))
                .expectEvents(new ProductCreatedEvent(
                        EVENT_ID, OCCURRED_AT, PRODUCT_ID, CATEGORY_ID,
                        "Laptop Pro", new BigDecimal("1299.90"), 10, ProductStatus.AVAILABLE));
    }

    @Test
    void rejectsAvailableProductWithZeroStock() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(
                        EVENT_ID, OCCURRED_AT, PRODUCT_ID, CATEGORY_ID,
                        "Laptop Pro", new BigDecimal("1299.90"), 0, ProductStatus.AVAILABLE))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativePrice() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(
                        EVENT_ID, OCCURRED_AT, PRODUCT_ID, CATEGORY_ID,
                        "Laptop Pro", new BigDecimal("-10.00"), 5, ProductStatus.AVAILABLE))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void updatesProductDetails() {
        UUID updateId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        fixture.given(createdEvent(10, ProductStatus.AVAILABLE))
                .when(new UpdateProductCommand(updateId, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, "cat-2", "Laptop Max", new BigDecimal("1499.00")))
                .expectEvents(new ProductUpdatedEvent(updateId, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, "cat-2", "Laptop Max", new BigDecimal("1499.00")));
    }

    @Test
    void adjustsStockToOutOfStockAndBackToAvailable() {
        UUID e1 = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID e2 = UUID.fromString("33333333-3333-3333-3333-333333333333");

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE))
                .when(new AdjustStockCommand(e1, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, -5, "Manual audit"))
                .expectEvents(new StockAdjustedEvent(e1, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, -5, 0, ProductStatus.OUT_OF_STOCK, "Manual audit"));

        fixture.given(createdEvent(0, ProductStatus.OUT_OF_STOCK))
                .when(new AdjustStockCommand(e2, OCCURRED_AT.plusSeconds(20), PRODUCT_ID, 8, "Replenishment"))
                .expectEvents(new StockAdjustedEvent(e2, OCCURRED_AT.plusSeconds(20), PRODUCT_ID, 8, 8, ProductStatus.AVAILABLE, "Replenishment"));
    }

    @Test
    void rejectsAdjustmentCausingNegativeStock() {
        fixture.given(createdEvent(3, ProductStatus.AVAILABLE))
                .when(new AdjustStockCommand(UUID.randomUUID(), OCCURRED_AT.plusSeconds(10), PRODUCT_ID, -5, "Too much"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void transitionsToInProductionAndDiscontinued() {
        UUID e1 = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID e2 = UUID.fromString("33333333-3333-3333-3333-333333333333");

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE))
                .when(new ChangeProductStatusCommand(e1, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, ProductStatus.IN_PRODUCTION))
                .expectEvents(new ProductStatusChangedEvent(e1, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, ProductStatus.AVAILABLE, ProductStatus.IN_PRODUCTION));

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE),
                        new ProductStatusChangedEvent(e1, OCCURRED_AT.plusSeconds(10), PRODUCT_ID, ProductStatus.AVAILABLE, ProductStatus.DISCONTINUED))
                .when(new ChangeProductStatusCommand(e2, OCCURRED_AT.plusSeconds(20), PRODUCT_ID, ProductStatus.AVAILABLE))
                .expectException(IllegalStateException.class);
    }

    @Test
    void reservesAndReleasesStockIdempotently() {
        UUID reserveId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        UUID releaseId = UUID.fromString("55555555-5555-5555-5555-555555555555");

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE))
                .when(new ReserveStockCommand(reserveId, OCCURRED_AT.plusSeconds(10), "res-1", "ord-1", PRODUCT_ID, 5))
                .expectEvents(new StockReservedEvent(reserveId, OCCURRED_AT.plusSeconds(10), "res-1", "ord-1", PRODUCT_ID, 5, 0));

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE),
                        new StockReservedEvent(reserveId, OCCURRED_AT.plusSeconds(10), "res-1", "ord-1", PRODUCT_ID, 5, 0))
                .when(new ReserveStockCommand(reserveId, OCCURRED_AT.plusSeconds(10), "res-1", "ord-1", PRODUCT_ID, 5))
                .expectNoEvents();

        fixture.given(createdEvent(5, ProductStatus.AVAILABLE),
                        new StockReservedEvent(reserveId, OCCURRED_AT.plusSeconds(10), "res-1", "ord-1", PRODUCT_ID, 5, 0))
                .when(new ReleaseStockCommand(releaseId, OCCURRED_AT.plusSeconds(20), "res-1", "ord-1", PRODUCT_ID, 5))
                .expectEvents(new StockReleasedEvent(releaseId, OCCURRED_AT.plusSeconds(20), "res-1", "ord-1", PRODUCT_ID, 5, 5));
    }

    @Test
    void emitsReservationFailedWhenStockInsufficient() {
        UUID failId = UUID.fromString("66666666-6666-6666-6666-666666666666");
        fixture.given(createdEvent(2, ProductStatus.AVAILABLE))
                .when(new ReserveStockCommand(failId, OCCURRED_AT.plusSeconds(10), "res-2", "ord-2", PRODUCT_ID, 5))
                .expectEvents(new StockReservationFailedEvent(failId, OCCURRED_AT.plusSeconds(10), "res-2", "ord-2", PRODUCT_ID,
                        "Insufficient stock: requested 5, available 2"));
    }

    private ProductCreatedEvent createdEvent(int stock, ProductStatus status) {
        return new ProductCreatedEvent(
                EVENT_ID, OCCURRED_AT, PRODUCT_ID, CATEGORY_ID,
                "Laptop Pro", new BigDecimal("1299.90"), stock, status);
    }
}
