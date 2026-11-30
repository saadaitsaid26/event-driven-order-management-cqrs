package com.enset.ordermanagement.customer.domain;

import java.time.Instant;
import java.util.UUID;

final class CustomerValidation {

    private CustomerValidation() {
    }

    static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    static String email(String value) {
        String email = requiredText(value, "Email");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Email must be a valid address");
        }
        return email;
    }

    static UUID eventId(UUID eventId) {
        return eventId == null ? UUID.randomUUID() : eventId;
    }

    static Instant occurredAt(Instant occurredAt) {
        return occurredAt == null ? Instant.now() : occurredAt;
    }
}
