package com.enset.ordermanagement.customer.query;

import com.enset.ordermanagement.customer.event.CustomerCreatedEvent;
import com.enset.ordermanagement.customer.event.CustomerDeactivatedEvent;
import com.enset.ordermanagement.customer.event.CustomerUpdatedEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tracking processor projecting customer events into MySQL. Upserts make the
 * projection idempotent when Axon replays a token or delivers an event twice.
 */
@Component
@ProcessingGroup("customer-projection")
public class CustomerProjection {

    private final CustomerRepository repository;

    public CustomerProjection(CustomerRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @Transactional
    public void on(CustomerCreatedEvent event) {
        CustomerView view = repository.findById(event.customerId())
                .orElseGet(() -> new CustomerView(
                        event.customerId(), event.name(), event.address(), event.email(),
                        event.phone(), true, event.occurredAt(), event.occurredAt()));
        view.applyCreated(event.name(), event.address(), event.email(), event.phone(), event.occurredAt());
        repository.save(view);
    }

    @EventHandler
    @Transactional
    public void on(CustomerUpdatedEvent event) {
        CustomerView view = repository.findById(event.customerId())
                .orElseGet(() -> new CustomerView(
                        event.customerId(), event.name(), event.address(), event.email(),
                        event.phone(), true, event.occurredAt(), event.occurredAt()));
        view.applyUpdated(event.name(), event.address(), event.email(), event.phone(), event.occurredAt());
        repository.save(view);
    }

    @EventHandler
    @Transactional
    public void on(CustomerDeactivatedEvent event) {
        repository.findById(event.customerId()).ifPresent(view -> {
            view.applyDeactivated(event.occurredAt());
            repository.save(view);
        });
    }
}
