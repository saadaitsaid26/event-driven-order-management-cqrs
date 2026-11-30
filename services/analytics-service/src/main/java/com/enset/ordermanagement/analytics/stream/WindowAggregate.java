package com.enset.ordermanagement.analytics.stream;

import com.enset.ordermanagement.contracts.OrderIntegrationEvent;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Mutable-free aggregation state serialized inside Kafka Streams window stores.
 */
public record WindowAggregate(
        long orderCount,
        BigDecimal totalAmount,
        String currency) {

    public static final String DEFAULT_CURRENCY = "EUR";

    public static WindowAggregate empty() {
        return new WindowAggregate(0L, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), DEFAULT_CURRENCY);
    }

    public WindowAggregate add(OrderIntegrationEvent event) {
        BigDecimal addition = event.totalAmount() == null
                ? BigDecimal.ZERO
                : event.totalAmount().setScale(2, RoundingMode.HALF_UP);
        String resolvedCurrency = event.currency() == null || event.currency().isBlank()
                ? currency
                : event.currency();
        return new WindowAggregate(
                orderCount + 1L,
                totalAmount.add(addition).setScale(2, RoundingMode.HALF_UP),
                resolvedCurrency);
    }
}
