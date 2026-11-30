package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.domain.OrderStatus;

public record ListOrdersQuery(String customerId, OrderStatus status) {
}
