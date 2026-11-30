package com.enset.ordermanagement.analytics.query;

import com.enset.ordermanagement.analytics.stream.WindowResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(AnalyticsWindowConsumer.class)
class AnalyticsWindowConsumerTest {

    @Autowired
    private AnalyticsWindowConsumer consumer;

    @Autowired
    private OrderWindowRepository repository;

    @Test
    void upsertsWindowResultsIdempotently() {
        Instant start = Instant.parse("2026-03-01T10:00:00Z");
        Instant end = start.plusSeconds(5);

        consumer.onWindow(new WindowResult(start, end, 1L, new BigDecimal("50.00"), "EUR"));
        consumer.onWindow(new WindowResult(start, end, 2L, new BigDecimal("125.50"), "EUR"));

        assertThat(repository.findAll()).hasSize(1);
        OrderWindowView view = repository.findById(start).orElseThrow();
        assertThat(view.getOrderCount()).isEqualTo(2L);
        assertThat(view.getTotalAmount()).isEqualByComparingTo("125.50");
    }
}
