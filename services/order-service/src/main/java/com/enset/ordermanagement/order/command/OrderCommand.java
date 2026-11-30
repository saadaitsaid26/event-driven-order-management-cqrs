package com.enset.ordermanagement.order.command;

import java.time.Instant;
import java.util.UUID;

public interface OrderCommand {

    UUID eventId();

    Instant occurredAt();
}
