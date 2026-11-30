package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.query.OrderLineView;

import java.math.BigDecimal;

public record OrderLineResponse(
        String lineId,
        String productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercent,
        BigDecimal lineTotal) {

    public static OrderLineResponse from(OrderLineView view) {
        return new OrderLineResponse(
                view.getLineId(),
                view.getProductId(),
                view.getProductName(),
                view.getQuantity(),
                view.getUnitPrice(),
                view.getDiscountPercent(),
                view.getLineTotal());
    }
}
