package com.enset.ordermanagement.order.query;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderDetailRepository extends JpaRepository<OrderDetailView, String> {
}
