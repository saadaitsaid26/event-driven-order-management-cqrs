package com.enset.ordermanagement.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class OrderValidation {

    public static final String DEFAULT_CURRENCY = "EUR";
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private OrderValidation() {
    }

    public static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    public static BigDecimal positiveMoney(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(field + " must be strictly positive");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal discountPercent(BigDecimal value) {
        BigDecimal normalized = value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) < 0 || normalized.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException("Discount percent must be between 0 and 100");
        }
        return normalized;
    }

    public static List<OrderLine> nonEmptyLines(List<OrderLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one order line");
        }
        return List.copyOf(lines);
    }

    public static LocalDate validateDeliveryDate(LocalDate orderDate, LocalDate deliveryDate) {
        LocalDate effectiveDelivery = deliveryDate == null ? orderDate.plusDays(3) : deliveryDate;
        if (effectiveDelivery.isBefore(orderDate)) {
            throw new IllegalArgumentException("Delivery date cannot precede order date");
        }
        return effectiveDelivery;
    }

    public static BigDecimal sumTotals(List<OrderLine> lines) {
        return lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static UUID eventId(UUID eventId) {
        return eventId == null ? UUID.randomUUID() : eventId;
    }

    public static Instant occurredAt(Instant occurredAt) {
        return occurredAt == null ? Instant.now() : occurredAt;
    }
}
