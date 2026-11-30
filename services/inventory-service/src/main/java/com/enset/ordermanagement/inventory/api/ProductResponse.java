package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.query.ProductView;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        String productId,
        String categoryId,
        String categoryName,
        String name,
        BigDecimal price,
        int stockQuantity,
        ProductStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static ProductResponse from(ProductView view) {
        return new ProductResponse(
                view.getProductId(),
                view.getCategoryId(),
                view.getCategoryName(),
                view.getName(),
                view.getPrice(),
                view.getStockQuantity(),
                view.getStatus(),
                view.getCreatedAt(),
                view.getUpdatedAt());
    }
}
