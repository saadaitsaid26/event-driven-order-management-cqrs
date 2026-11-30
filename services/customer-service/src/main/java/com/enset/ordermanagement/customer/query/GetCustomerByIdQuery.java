package com.enset.ordermanagement.customer.query;

/**
 * Axon query to retrieve a single customer projection by identifier.
 */
public record GetCustomerByIdQuery(String customerId) {
}
