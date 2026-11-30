package com.enset.ordermanagement.order.api;

import java.util.List;

/**
 * Typed wrapper so Axon Jackson serialization preserves element types across Axon Server.
 */
public record OrderHistoryListResponse(List<OrderHistoryResponse> items) {
}
