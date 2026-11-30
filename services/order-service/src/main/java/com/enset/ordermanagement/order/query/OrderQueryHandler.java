package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.api.OrderDetailResponse;
import com.enset.ordermanagement.order.api.OrderHistoryListResponse;
import com.enset.ordermanagement.order.api.OrderHistoryResponse;
import com.enset.ordermanagement.order.api.OrderNotFoundException;
import com.enset.ordermanagement.order.api.OrderSummaryListResponse;
import com.enset.ordermanagement.order.api.OrderSummaryResponse;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class OrderQueryHandler {

    private final OrderSummaryRepository summaryRepository;
    private final OrderDetailRepository detailRepository;
    private final OrderHistoryRepository historyRepository;

    public OrderQueryHandler(OrderSummaryRepository summaryRepository,
                             OrderDetailRepository detailRepository,
                             OrderHistoryRepository historyRepository) {
        this.summaryRepository = summaryRepository;
        this.detailRepository = detailRepository;
        this.historyRepository = historyRepository;
    }

    @QueryHandler
    public OrderSummaryListResponse handle(ListOrdersQuery query) {
        String customerId = query.customerId() == null || query.customerId().isBlank()
                ? null
                : query.customerId().trim();
        return new OrderSummaryListResponse(summaryRepository.search(customerId, query.status()).stream()
                .map(OrderSummaryResponse::from)
                .toList());
    }

    @QueryHandler
    public OrderDetailResponse handle(GetOrderByIdQuery query) {
        return detailRepository.findById(query.orderId())
                .map(OrderDetailResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
    }

    @QueryHandler
    public OrderHistoryListResponse handle(GetOrderHistoryQuery query) {
        if (!detailRepository.existsById(query.orderId())) {
            throw new OrderNotFoundException(query.orderId());
        }
        return new OrderHistoryListResponse(historyRepository.findByOrderIdOrderByOccurredAtAscHistoryIdAsc(query.orderId()).stream()
                .map(OrderHistoryResponse::from)
                .toList());
    }
}
