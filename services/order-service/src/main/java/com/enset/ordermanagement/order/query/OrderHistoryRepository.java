package com.enset.ordermanagement.order.query;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderHistoryRepository extends JpaRepository<OrderHistoryView, Long> {

    boolean existsByEventId(String eventId);

    List<OrderHistoryView> findByOrderIdOrderByOccurredAtAscHistoryIdAsc(String orderId);
}
