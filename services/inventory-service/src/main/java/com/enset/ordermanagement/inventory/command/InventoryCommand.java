package com.enset.ordermanagement.inventory.command;

import java.time.Instant;
import java.util.UUID;

public interface InventoryCommand {

    UUID eventId();

    Instant occurredAt();
}
