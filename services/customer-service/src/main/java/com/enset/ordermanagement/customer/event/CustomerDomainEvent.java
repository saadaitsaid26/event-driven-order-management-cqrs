package com.enset.ordermanagement.customer.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public interface CustomerDomainEvent extends Serializable {

    UUID eventId();

    Instant occurredAt();

    String customerId();
}
