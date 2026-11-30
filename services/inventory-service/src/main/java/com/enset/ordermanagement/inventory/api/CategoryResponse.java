package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.query.CategoryView;

import java.time.Instant;

public record CategoryResponse(
        String categoryId,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt) {

    public static CategoryResponse from(CategoryView view) {
        return new CategoryResponse(
                view.getCategoryId(),
                view.getName(),
                view.getDescription(),
                view.getCreatedAt(),
                view.getUpdatedAt());
    }
}
