package com.enset.ordermanagement.contracts;

import java.math.BigDecimal;

/**
 * Immutable snapshot of an order line carried by integration events.
 *
 * @param discountPercent discount percentage in the range 0..100
 */
public record OrderLinePayload(
        String lineId,
        String productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercent,
        BigDecimal lineTotal
) {
}
