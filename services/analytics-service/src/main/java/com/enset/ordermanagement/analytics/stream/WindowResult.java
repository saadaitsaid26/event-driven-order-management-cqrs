package com.enset.ordermanagement.analytics.stream;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Emitted five-second tumbling window summary published to {@code analytics.order-windows.v1}.
 */
public record WindowResult(
        Instant windowStart,
        Instant windowEnd,
        long orderCount,
        BigDecimal totalAmount,
        String currency) {
}
