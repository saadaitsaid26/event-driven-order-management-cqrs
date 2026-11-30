package com.enset.ordermanagement.order.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public interface OrderDomainEvent extends Serializable {

    UUID eventId();

    Instant occurredAt();

    String orderId();
}
