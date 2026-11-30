package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * MySQL read model for products with denormalized category name.
 */
@Entity
@Table(name = "product_view")
public class ProductView {

    @Id
    @Column(name = "product_id", length = 36, nullable = false)
    private String productId;

    @Column(name = "category_id", length = 36, nullable = false)
    private String categoryId;

    @Column(name = "category_name", length = 120, nullable = false)
    private String categoryName;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProductStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProductView() {
    }

    public ProductView(String productId, String categoryId, String categoryName, String name,
                       BigDecimal price, int stockQuantity, ProductStatus status,
                       Instant createdAt, Instant updatedAt) {
        this.productId = productId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void applyCreated(String categoryId, String categoryName, String name,
                             BigDecimal price, int stockQuantity, ProductStatus status, Instant occurredAt) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.status = status;
        this.createdAt = occurredAt;
        this.updatedAt = occurredAt;
    }

    public void applyUpdated(String categoryId, String categoryName, String name,
                             BigDecimal price, Instant occurredAt) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.price = price;
        this.updatedAt = occurredAt;
    }

    public void applyCategoryRenamed(String categoryName, Instant occurredAt) {
        this.categoryName = categoryName;
        this.updatedAt = occurredAt;
    }

    public void applyStockChange(int newStock, ProductStatus newStatus, Instant occurredAt) {
        this.stockQuantity = newStock;
        this.status = newStatus;
        this.updatedAt = occurredAt;
    }

    public void applyStatusChanged(ProductStatus newStatus, Instant occurredAt) {
        this.status = newStatus;
        this.updatedAt = occurredAt;
    }

    public String getProductId() {
        return productId;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
