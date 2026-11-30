package com.enset.ordermanagement.customer.command;

import java.time.Instant;
import java.util.UUID;

/**
 * Common metadata carried by every customer command. The explicit event id and
 * timestamp make command handling deterministic and simplify tracing/idempotency.
 */
public interface CustomerCommand {

    UUID eventId();

    Instant occurredAt();
}
