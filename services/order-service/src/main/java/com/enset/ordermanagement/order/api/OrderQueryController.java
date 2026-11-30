package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.query.GetOrderByIdQuery;
import com.enset.ordermanagement.order.query.GetOrderHistoryQuery;
import com.enset.ordermanagement.order.query.ListOrdersQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderQueryController {

    private final QueryGateway queryGateway;

    public OrderQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public List<OrderSummaryResponse> list(@RequestParam(required = false) String customerId,
                                           @RequestParam(required = false) OrderStatus status) {
        return queryGateway.query(
                new ListOrdersQuery(customerId, status),
                ResponseTypes.instanceOf(OrderSummaryListResponse.class)).join().items();
    }

    @GetMapping("/{orderId}")
    public OrderDetailResponse get(@PathVariable String orderId) {
        return queryGateway.query(
                new GetOrderByIdQuery(orderId),
                ResponseTypes.instanceOf(OrderDetailResponse.class)).join();
    }

    @GetMapping("/{orderId}/history")
    public List<OrderHistoryResponse> history(@PathVariable String orderId) {
        return queryGateway.query(
                new GetOrderHistoryQuery(orderId),
                ResponseTypes.instanceOf(OrderHistoryListResponse.class)).join().items();
    }
}
