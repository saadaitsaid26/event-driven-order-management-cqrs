package com.enset.ordermanagement.customer.domain;

import com.enset.ordermanagement.customer.command.CreateCustomerCommand;
import com.enset.ordermanagement.customer.command.DeactivateCustomerCommand;
import com.enset.ordermanagement.customer.command.UpdateCustomerCommand;
import com.enset.ordermanagement.customer.event.CustomerCreatedEvent;
import com.enset.ordermanagement.customer.event.CustomerDeactivatedEvent;
import com.enset.ordermanagement.customer.event.CustomerUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

class CustomerAggregateTest {

    private static final String CUSTOMER_ID = "customer-1";
    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant OCCURRED_AT = Instant.parse("2026-01-15T10:15:30Z");

    private AggregateTestFixture<CustomerAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CustomerAggregate.class);
    }

    @Test
    void createsCustomerFromCommand() {
        fixture.givenNoPriorActivity()
                .when(createCommand())
                .expectEvents(createdEvent());
    }

    @Test
    void updatesActiveCustomer() {
        fixture.given(createdEvent())
                .when(new UpdateCustomerCommand(
                        UUID.fromString("22222222-2222-2222-2222-222222222222"),
                        OCCURRED_AT.plusSeconds(60),
                        CUSTOMER_ID,
                        "New Name",
                        "New Address",
                        "new@example.com",
                        "+212600000002"))
                .expectEvents(new CustomerUpdatedEvent(
                        UUID.fromString("22222222-2222-2222-2222-222222222222"),
                        OCCURRED_AT.plusSeconds(60),
                        CUSTOMER_ID,
                        "New Name",
                        "New Address",
                        "new@example.com",
                        "+212600000002"));
    }

    @Test
    void deactivatesActiveCustomer() {
        fixture.given(createdEvent())
                .when(new DeactivateCustomerCommand(
                        UUID.fromString("33333333-3333-3333-3333-333333333333"),
                        OCCURRED_AT.plusSeconds(120),
                        CUSTOMER_ID))
                .expectEvents(new CustomerDeactivatedEvent(
                        UUID.fromString("33333333-3333-3333-3333-333333333333"),
                        OCCURRED_AT.plusSeconds(120),
                        CUSTOMER_ID));
    }

    @Test
    void rejectsUpdateOnDeactivatedCustomer() {
        fixture.given(createdEvent(), deactivatedEvent())
                .when(new UpdateCustomerCommand(UUID.randomUUID(), OCCURRED_AT.plusSeconds(180),
                        CUSTOMER_ID, "Name", "Address", "mail@example.com", "+212600000003"))
                .expectException(IllegalStateException.class);
    }

    @Test
    void rejectsSecondDeactivation() {
        fixture.given(createdEvent(), deactivatedEvent())
                .when(new DeactivateCustomerCommand(UUID.randomUUID(), OCCURRED_AT.plusSeconds(180), CUSTOMER_ID))
                .expectException(IllegalStateException.class);
    }

    @Test
    void rejectsInvalidEmailOnCreation() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand(EVENT_ID, OCCURRED_AT, CUSTOMER_ID,
                        "Alice", "Address", "not-an-email", "+212600000001"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void rejectsBlankNameOnCreation() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand(EVENT_ID, OCCURRED_AT, CUSTOMER_ID,
                        "   ", "Address", "alice@example.com", "+212600000001"))
                .expectException(IllegalArgumentException.class);
    }

    private CreateCustomerCommand createCommand() {
        return new CreateCustomerCommand(
                EVENT_ID,
                OCCURRED_AT,
                CUSTOMER_ID,
                "Alice Martin",
                "12 rue des Fleurs, Casablanca",
                "alice@example.com",
                "+212600000001");
    }

    private CustomerCreatedEvent createdEvent() {
        return new CustomerCreatedEvent(
                EVENT_ID,
                OCCURRED_AT,
                CUSTOMER_ID,
                "Alice Martin",
                "12 rue des Fleurs, Casablanca",
                "alice@example.com",
                "+212600000001");
    }

    private CustomerDeactivatedEvent deactivatedEvent() {
        return new CustomerDeactivatedEvent(
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                OCCURRED_AT.plusSeconds(120),
                CUSTOMER_ID);
    }
}
