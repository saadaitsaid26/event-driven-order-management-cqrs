package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.contracts.inventory.StockReleasedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservedEvent;
import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.event.CategoryCreatedEvent;
import com.enset.ordermanagement.inventory.event.CategoryUpdatedEvent;
import com.enset.ordermanagement.inventory.event.ProductCreatedEvent;
import com.enset.ordermanagement.inventory.event.ProductStatusChangedEvent;
import com.enset.ordermanagement.inventory.event.StockAdjustedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(InventoryProjection.class)
class InventoryProjectionTest {

    private static final Instant T0 = Instant.parse("2026-02-01T09:00:00Z");

    @Autowired
    private InventoryProjection projection;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void projectsCategoriesProductsAndStockTransitions() {
        projection.on(new CategoryCreatedEvent(UUID.randomUUID(), T0, "cat-1", "Electronics", "Hardware"));
        projection.on(new ProductCreatedEvent(UUID.randomUUID(), T0.plusSeconds(1), "prod-1", "cat-1",
                "Keyboard", new BigDecimal("89.50"), 10, ProductStatus.AVAILABLE));

        ProductView product = productRepository.findById("prod-1").orElseThrow();
        assertThat(product.getCategoryName()).isEqualTo("Electronics");
        assertThat(product.getStockQuantity()).isEqualTo(10);

        projection.on(new CategoryUpdatedEvent(UUID.randomUUID(), T0.plusSeconds(2), "cat-1", "Peripherals", "Input devices"));
        assertThat(productRepository.findById("prod-1").orElseThrow().getCategoryName()).isEqualTo("Peripherals");

        projection.on(new StockReservedEvent(UUID.randomUUID(), T0.plusSeconds(3), "res-1", "ord-1", "prod-1", 10, 0));
        ProductView depleted = productRepository.findById("prod-1").orElseThrow();
        assertThat(depleted.getStockQuantity()).isZero();
        assertThat(depleted.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);

        projection.on(new StockReleasedEvent(UUID.randomUUID(), T0.plusSeconds(4), "res-1", "ord-1", "prod-1", 10, 10));
        ProductView restored = productRepository.findById("prod-1").orElseThrow();
        assertThat(restored.getStockQuantity()).isEqualTo(10);
        assertThat(restored.getStatus()).isEqualTo(ProductStatus.AVAILABLE);

        projection.on(new StockAdjustedEvent(UUID.randomUUID(), T0.plusSeconds(5), "prod-1", -2, 8, ProductStatus.AVAILABLE, "Audit"));
        projection.on(new ProductStatusChangedEvent(UUID.randomUUID(), T0.plusSeconds(6), "prod-1", ProductStatus.AVAILABLE, ProductStatus.IN_PRODUCTION));

        List<ProductView> filtered = productRepository.search("cat-1", ProductStatus.IN_PRODUCTION, "key");
        assertThat(filtered).hasSize(1);
        assertThat(filtered.getFirst().getStockQuantity()).isEqualTo(8);
    }
}
