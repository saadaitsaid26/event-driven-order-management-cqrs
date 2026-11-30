package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.query.OrderSummaryView;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record OrderSummaryResponse(
        String orderId,
        String customerId,
        String customerName,
        LocalDate orderDate,
        LocalDate deliveryDate,
        String deliveryAddress,
        OrderStatus status,
        BigDecimal totalAmount,
        String currency,
        int lineCount,
        Instant updatedAt) {

    public static OrderSummaryResponse from(OrderSummaryView view) {
        return new OrderSummaryResponse(
                view.getOrderId(),
                view.getCustomerId(),
                view.getCustomerName(),
                view.getOrderDate(),
                view.getDeliveryDate(),
                view.getDeliveryAddress(),
                view.getStatus(),
                view.getTotalAmount(),
                view.getCurrency(),
                view.getLineCount(),
                view.getUpdatedAt());
    }
}
