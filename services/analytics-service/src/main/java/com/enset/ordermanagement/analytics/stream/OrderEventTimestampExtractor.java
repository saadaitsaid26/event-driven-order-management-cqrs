package com.enset.ordermanagement.analytics.stream;

import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.streams.processor.TimestampExtractor;

/**
 * Extracts domain event-time ({@code occurredAt}) so five-second tumbling windows
 * reflect when orders were created rather than broker ingestion time.
 */
public class OrderEventTimestampExtractor implements TimestampExtractor {

    @Override
    public long extract(ConsumerRecord<Object, Object> record, long partitionTime) {
        if (record.value() instanceof OrderIntegrationEvent event && event.occurredAt() != null) {
            return event.occurredAt().toEpochMilli();
        }
        return record.timestamp() >= 0 ? record.timestamp() : partitionTime;
    }
}
