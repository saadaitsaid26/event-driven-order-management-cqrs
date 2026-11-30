package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.query.OrderDetailView;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderDetailResponse(
        String orderId,
        String customerId,
        String customerName,
        LocalDate orderDate,
        LocalDate deliveryDate,
        String deliveryAddress,
        OrderStatus status,
        BigDecimal totalAmount,
        String currency,
        String failureReason,
        Instant createdAt,
        Instant updatedAt,
        List<OrderLineResponse> lines) {

    public static OrderDetailResponse from(OrderDetailView view) {
        return new OrderDetailResponse(
                view.getOrderId(),
                view.getCustomerId(),
                view.getCustomerName(),
                view.getOrderDate(),
                view.getDeliveryDate(),
                view.getDeliveryAddress(),
                view.getStatus(),
                view.getTotalAmount(),
                view.getCurrency(),
                view.getFailureReason(),
                view.getCreatedAt(),
                view.getUpdatedAt(),
                view.getLines().stream().map(OrderLineResponse::from).toList());
    }
}
