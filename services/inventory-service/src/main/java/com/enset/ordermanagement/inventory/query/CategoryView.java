package com.enset.ordermanagement.inventory.query;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * MySQL read model for product categories.
 */
@Entity
@Table(name = "category_view")
public class CategoryView {

    @Id
    @Column(name = "category_id", length = 36, nullable = false)
    private String categoryId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CategoryView() {
    }

    public CategoryView(String categoryId, String name, String description,
                        Instant createdAt, Instant updatedAt) {
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void applyCreated(String name, String description, Instant occurredAt) {
        this.name = name;
        this.description = description;
        this.createdAt = occurredAt;
        this.updatedAt = occurredAt;
    }

    public void applyUpdated(String name, String description, Instant occurredAt) {
        this.name = name;
        this.description = description;
        this.updatedAt = occurredAt;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
