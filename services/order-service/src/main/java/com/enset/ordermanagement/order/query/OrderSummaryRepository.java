package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderSummaryRepository extends JpaRepository<OrderSummaryView, String> {

    @Query("""
            select o from OrderSummaryView o
            where (:customerId is null or o.customerId = :customerId)
              and (:status is null or o.status = :status)
            order by o.updatedAt desc
            """)
    List<OrderSummaryView> search(@Param("customerId") String customerId,
                                  @Param("status") OrderStatus status);
}
