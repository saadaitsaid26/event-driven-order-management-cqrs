package com.enset.ordermanagement.inventory.api;

import java.util.List;

/**
 * Typed wrapper so Axon Jackson serialization preserves element types across Axon Server.
 */
public record CategoryListResponse(List<CategoryResponse> items) {
}
