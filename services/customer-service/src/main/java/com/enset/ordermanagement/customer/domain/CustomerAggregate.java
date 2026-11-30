package com.enset.ordermanagement.customer.domain;

import com.enset.ordermanagement.customer.command.CreateCustomerCommand;
import com.enset.ordermanagement.customer.command.DeactivateCustomerCommand;
import com.enset.ordermanagement.customer.command.UpdateCustomerCommand;
import com.enset.ordermanagement.customer.event.CustomerCreatedEvent;
import com.enset.ordermanagement.customer.event.CustomerDeactivatedEvent;
import com.enset.ordermanagement.customer.event.CustomerUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Event-sourced customer aggregate. All state is rebuilt from domain events;
 * commands only validate invariants and append events.
 */
@Aggregate
public class CustomerAggregate {

    @AggregateIdentifier
    private String customerId;
    private String name;
    private String address;
    private String email;
    private String phone;
    private boolean active;
    private java.time.Instant createdAt;
    private java.time.Instant updatedAt;

    protected CustomerAggregate() {
        // Required by Axon for event-sourced rehydration.
    }

    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand command) {
        String name = CustomerValidation.requiredText(command.name(), "Name");
        String address = CustomerValidation.requiredText(command.address(), "Address");
        String email = CustomerValidation.email(command.email());
        String phone = CustomerValidation.requiredText(command.phone(), "Phone");

        apply(new CustomerCreatedEvent(
                CustomerValidation.eventId(command.eventId()),
                CustomerValidation.occurredAt(command.occurredAt()),
                command.customerId(),
                name,
                address,
                email,
                phone));
    }

    @CommandHandler
    public void handle(UpdateCustomerCommand command) {
        ensureActive();
        String name = CustomerValidation.requiredText(command.name(), "Name");
        String address = CustomerValidation.requiredText(command.address(), "Address");
        String email = CustomerValidation.email(command.email());
        String phone = CustomerValidation.requiredText(command.phone(), "Phone");

        apply(new CustomerUpdatedEvent(
                CustomerValidation.eventId(command.eventId()),
                CustomerValidation.occurredAt(command.occurredAt()),
                customerId,
                name,
                address,
                email,
                phone));
    }

    @CommandHandler
    public void handle(DeactivateCustomerCommand command) {
        ensureActive();
        apply(new CustomerDeactivatedEvent(
                CustomerValidation.eventId(command.eventId()),
                CustomerValidation.occurredAt(command.occurredAt()),
                customerId));
    }

    @EventSourcingHandler
    public void on(CustomerCreatedEvent event) {
        this.customerId = event.customerId();
        this.name = event.name();
        this.address = event.address();
        this.email = event.email();
        this.phone = event.phone();
        this.active = true;
        this.createdAt = event.occurredAt();
        this.updatedAt = event.occurredAt();
    }

    @EventSourcingHandler
    public void on(CustomerUpdatedEvent event) {
        this.name = event.name();
        this.address = event.address();
        this.email = event.email();
        this.phone = event.phone();
        this.updatedAt = event.occurredAt();
    }

    @EventSourcingHandler
    public void on(CustomerDeactivatedEvent event) {
        this.active = false;
        this.updatedAt = event.occurredAt();
    }

    private void ensureActive() {
        if (!active) {
            throw new IllegalStateException("Customer " + customerId + " is deactivated");
        }
    }
}
