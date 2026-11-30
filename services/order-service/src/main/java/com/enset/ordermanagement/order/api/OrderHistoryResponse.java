package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.query.OrderHistoryView;

import java.time.Instant;

public record OrderHistoryResponse(
        Long historyId,
        String eventId,
        String orderId,
        String eventType,
        Instant occurredAt,
        String description) {

    public static OrderHistoryResponse from(OrderHistoryView view) {
        return new OrderHistoryResponse(
                view.getHistoryId(),
                view.getEventId(),
                view.getOrderId(),
                view.getEventType(),
                view.getOccurredAt(),
                view.getDescription());
    }
}
