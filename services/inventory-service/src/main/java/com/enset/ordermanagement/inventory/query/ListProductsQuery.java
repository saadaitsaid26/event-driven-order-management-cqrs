package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.inventory.domain.ProductStatus;

public record ListProductsQuery(String categoryId, ProductStatus status, String search) {
}
