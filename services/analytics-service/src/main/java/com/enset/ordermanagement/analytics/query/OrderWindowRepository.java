package com.enset.ordermanagement.analytics.query;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderWindowRepository extends JpaRepository<OrderWindowView, Instant> {

    List<OrderWindowView> findAllByOrderByWindowStartDesc(Pageable pageable);

    Optional<OrderWindowView> findFirstByOrderByWindowStartDesc();
}
