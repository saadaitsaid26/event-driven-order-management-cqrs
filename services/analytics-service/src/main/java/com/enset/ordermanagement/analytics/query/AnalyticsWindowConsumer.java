package com.enset.ordermanagement.analytics.query;

import com.enset.ordermanagement.analytics.stream.WindowResult;
import com.enset.ordermanagement.contracts.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Persists five-second window results emitted by Kafka Streams into MySQL.
 * Upsert by {@code windowStart} guarantees idempotency across consumer retries.
 */
@Component
public class AnalyticsWindowConsumer {

    private final OrderWindowRepository repository;

    public AnalyticsWindowConsumer(OrderWindowRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_WINDOWS, groupId = "analytics-window-consumer")
    @Transactional
    public void onWindow(WindowResult result) {
        if (result == null || result.windowStart() == null || result.windowEnd() == null) {
            return;
        }
        Instant now = Instant.now();
        OrderWindowView view = repository.findById(result.windowStart())
                .orElseGet(() -> new OrderWindowView(
                        result.windowStart(),
                        result.windowEnd(),
                        result.orderCount(),
                        result.totalAmount(),
                        result.currency(),
                        now));
        view.updateFromStream(result.orderCount(), result.totalAmount(), result.currency(), now);
        repository.save(view);
    }
}
