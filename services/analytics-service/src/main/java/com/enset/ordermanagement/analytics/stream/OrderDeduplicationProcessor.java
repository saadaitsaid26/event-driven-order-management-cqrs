package com.enset.ordermanagement.analytics.stream;

import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import org.apache.kafka.streams.processor.api.Processor;
import org.apache.kafka.streams.processor.api.ProcessorContext;
import org.apache.kafka.streams.processor.api.Record;
import org.apache.kafka.streams.state.KeyValueStore;

/**
 * Stateful Kafka Streams processor ensuring each distinct orderId is counted at
 * most once even under at-least-once broker retries or duplicate delivery.
 */
public class OrderDeduplicationProcessor implements Processor<String, OrderIntegrationEvent, String, OrderIntegrationEvent> {

    public static final String STORE_NAME = "seen-orders-store";

    private ProcessorContext<String, OrderIntegrationEvent> context;
    private KeyValueStore<String, Long> seenOrdersStore;

    @Override
    public void init(ProcessorContext<String, OrderIntegrationEvent> context) {
        this.context = context;
        this.seenOrdersStore = context.getStateStore(STORE_NAME);
    }

    @Override
    public void process(Record<String, OrderIntegrationEvent> record) {
        OrderIntegrationEvent event = record.value();
        if (event == null || event.aggregateId() == null || event.aggregateId().isBlank()) {
            return;
        }
        String orderId = event.aggregateId();
        if (seenOrdersStore.get(orderId) != null) {
            return;
        }
        long timestamp = event.occurredAt() != null ? event.occurredAt().toEpochMilli() : record.timestamp();
        seenOrdersStore.put(orderId, timestamp);
        context.forward(record);
    }
}
