package com.enset.ordermanagement.order.domain;

import com.enset.ordermanagement.contracts.OrderLinePayload;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Immutable order line value object. Discount is a percentage in [0, 100].
 */
public record OrderLine(
        String lineId,
        String productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercent) implements Serializable {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public OrderLine {
        lineId = OrderValidation.requiredText(lineId, "Line ID");
        productId = OrderValidation.requiredText(productId, "Product ID");
        productName = OrderValidation.requiredText(productName, "Product name");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be strictly positive");
        }
        unitPrice = OrderValidation.positiveMoney(unitPrice, "Unit price");
        discountPercent = OrderValidation.discountPercent(discountPercent);
    }

    public BigDecimal lineTotal() {
        BigDecimal gross = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal factor = ONE_HUNDRED.subtract(discountPercent)
                .divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP);
        return gross.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    public OrderLinePayload toPayload() {
        return new OrderLinePayload(
                lineId,
                productId,
                productName,
                quantity,
                unitPrice,
                discountPercent,
                lineTotal());
    }
}
