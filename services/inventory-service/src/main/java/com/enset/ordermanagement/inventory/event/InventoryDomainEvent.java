package com.enset.ordermanagement.inventory.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public interface InventoryDomainEvent extends Serializable {

    UUID eventId();

    Instant occurredAt();
}
