package com.enset.ordermanagement.analytics.api;

import com.enset.ordermanagement.analytics.query.OrderWindowView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

public record OrderWindowResponse(
        Instant windowStart,
        Instant windowEnd,
        long orderCount,
        BigDecimal totalAmount,
        String currency,
        Instant updatedAt) {

    public static OrderWindowResponse from(OrderWindowView view) {
        return new OrderWindowResponse(
                view.getWindowStart(),
                view.getWindowEnd(),
                view.getOrderCount(),
                view.getTotalAmount(),
                view.getCurrency(),
                view.getUpdatedAt());
    }

    public static OrderWindowResponse empty() {
        return new OrderWindowResponse(
                null,
                null,
                0L,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                "EUR",
                null);
    }
}
