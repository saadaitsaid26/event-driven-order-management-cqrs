package com.enset.ordermanagement.customer.api;

import com.enset.ordermanagement.customer.query.CustomerView;

import java.time.Instant;

public record CustomerResponse(
        String customerId,
        String name,
        String address,
        String email,
        String phone,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static CustomerResponse from(CustomerView view) {
        return new CustomerResponse(
                view.getCustomerId(),
                view.getName(),
                view.getAddress(),
                view.getEmail(),
                view.getPhone(),
                view.isActive(),
                view.getCreatedAt(),
                view.getUpdatedAt());
    }
}
