package com.enset.ordermanagement.customer.query;

/**
 * Axon query to list or filter customer projections.
 */
public record ListCustomersQuery(Boolean active, String search) {
}
