package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.contracts.inventory.StockReleasedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservedEvent;
import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.event.CategoryCreatedEvent;
import com.enset.ordermanagement.inventory.event.CategoryUpdatedEvent;
import com.enset.ordermanagement.inventory.event.ProductCreatedEvent;
import com.enset.ordermanagement.inventory.event.ProductStatusChangedEvent;
import com.enset.ordermanagement.inventory.event.ProductUpdatedEvent;
import com.enset.ordermanagement.inventory.event.StockAdjustedEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Tracking processor projecting inventory domain events into MySQL views.
 */
@Component
@ProcessingGroup("inventory-projection")
public class InventoryProjection {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public InventoryProjection(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @EventHandler
    @Transactional
    public void on(CategoryCreatedEvent event) {
        CategoryView view = categoryRepository.findById(event.categoryId())
                .orElseGet(() -> new CategoryView(
                        event.categoryId(), event.name(), event.description(),
                        event.occurredAt(), event.occurredAt()));
        view.applyCreated(event.name(), event.description(), event.occurredAt());
        categoryRepository.save(view);
    }

    @EventHandler
    @Transactional
    public void on(CategoryUpdatedEvent event) {
        CategoryView view = categoryRepository.findById(event.categoryId())
                .orElseGet(() -> new CategoryView(
                        event.categoryId(), event.name(), event.description(),
                        event.occurredAt(), event.occurredAt()));
        view.applyUpdated(event.name(), event.description(), event.occurredAt());
        categoryRepository.save(view);

        List<ProductView> products = productRepository.findByCategoryId(event.categoryId());
        for (ProductView product : products) {
            product.applyCategoryRenamed(event.name(), event.occurredAt());
        }
        if (!products.isEmpty()) {
            productRepository.saveAll(products);
        }
    }

    @EventHandler
    @Transactional
    public void on(ProductCreatedEvent event) {
        String categoryName = resolveCategoryName(event.categoryId());
        ProductView view = productRepository.findById(event.productId())
                .orElseGet(() -> new ProductView(
                        event.productId(), event.categoryId(), categoryName, event.name(),
                        event.price(), event.stockQuantity(), event.status(),
                        event.occurredAt(), event.occurredAt()));
        view.applyCreated(event.categoryId(), categoryName, event.name(),
                event.price(), event.stockQuantity(), event.status(), event.occurredAt());
        productRepository.save(view);
    }

    @EventHandler
    @Transactional
    public void on(ProductUpdatedEvent event) {
        String categoryName = resolveCategoryName(event.categoryId());
        productRepository.findById(event.productId()).ifPresent(view -> {
            view.applyUpdated(event.categoryId(), categoryName, event.name(), event.price(), event.occurredAt());
            productRepository.save(view);
        });
    }

    @EventHandler
    @Transactional
    public void on(StockAdjustedEvent event) {
        productRepository.findById(event.productId()).ifPresent(view -> {
            view.applyStockChange(event.newStock(), event.newStatus(), event.occurredAt());
            productRepository.save(view);
        });
    }

    @EventHandler
    @Transactional
    public void on(ProductStatusChangedEvent event) {
        productRepository.findById(event.productId()).ifPresent(view -> {
            view.applyStatusChanged(event.newStatus(), event.occurredAt());
            productRepository.save(view);
        });
    }

    @EventHandler
    @Transactional
    public void on(StockReservedEvent event) {
        productRepository.findById(event.productId()).ifPresent(view -> {
            ProductStatus nextStatus = event.remainingStock() == 0 && view.getStatus() == ProductStatus.AVAILABLE
                    ? ProductStatus.OUT_OF_STOCK
                    : view.getStatus();
            view.applyStockChange(event.remainingStock(), nextStatus, event.occurredAt());
            productRepository.save(view);
        });
    }

    @EventHandler
    @Transactional
    public void on(StockReleasedEvent event) {
        productRepository.findById(event.productId()).ifPresent(view -> {
            ProductStatus nextStatus = event.remainingStock() > 0 && view.getStatus() == ProductStatus.OUT_OF_STOCK
                    ? ProductStatus.AVAILABLE
                    : view.getStatus();
            view.applyStockChange(event.remainingStock(), nextStatus, event.occurredAt());
            productRepository.save(view);
        });
    }

    private String resolveCategoryName(String categoryId) {
        return categoryRepository.findById(categoryId)
                .map(CategoryView::getName)
                .orElse("Unknown");
    }
}
