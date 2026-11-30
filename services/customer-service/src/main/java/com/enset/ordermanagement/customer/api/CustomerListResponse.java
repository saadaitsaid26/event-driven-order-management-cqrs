package com.enset.ordermanagement.customer.api;

import java.util.List;

/**
 * Typed wrapper so Axon Jackson serialization preserves element types across Axon Server.
 */
public record CustomerListResponse(List<CustomerResponse> items) {
}
