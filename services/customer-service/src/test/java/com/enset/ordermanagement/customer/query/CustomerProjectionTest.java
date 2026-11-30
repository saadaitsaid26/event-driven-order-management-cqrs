package com.enset.ordermanagement.customer.query;

import com.enset.ordermanagement.customer.event.CustomerCreatedEvent;
import com.enset.ordermanagement.customer.event.CustomerDeactivatedEvent;
import com.enset.ordermanagement.customer.event.CustomerUpdatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(CustomerProjection.class)
class CustomerProjectionTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:15:30Z");

    @Autowired
    private CustomerProjection projection;

    @Autowired
    private CustomerRepository repository;

    @Test
    void createsProjectionIdempotently() {
        CustomerCreatedEvent event = createdEvent();

        projection.on(event);
        projection.on(event);

        assertThat(repository.findAll()).hasSize(1);
        CustomerView view = repository.findById("customer-1").orElseThrow();
        assertThat(view.getName()).isEqualTo("Alice Martin");
        assertThat(view.getEmail()).isEqualTo("alice@example.com");
        assertThat(view.isActive()).isTrue();
        assertThat(view.getCreatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void updatesProjectedCustomer() {
        projection.on(createdEvent());
        projection.on(new CustomerUpdatedEvent(
                UUID.randomUUID(),
                CREATED_AT.plusSeconds(60),
                "customer-1",
                "Alice Dupont",
                "New address",
                "alice.dupont@example.com",
                "+212600000099"));

        CustomerView view = repository.findById("customer-1").orElseThrow();
        assertThat(view.getName()).isEqualTo("Alice Dupont");
        assertThat(view.getEmail()).isEqualTo("alice.dupont@example.com");
        assertThat(view.getUpdatedAt()).isEqualTo(CREATED_AT.plusSeconds(60));
    }

    @Test
    void deactivatesProjectedCustomer() {
        projection.on(createdEvent());
        projection.on(new CustomerDeactivatedEvent(
                UUID.randomUUID(), CREATED_AT.plusSeconds(120), "customer-1"));

        CustomerView view = repository.findById("customer-1").orElseThrow();
        assertThat(view.isActive()).isFalse();
        assertThat(view.getUpdatedAt()).isEqualTo(CREATED_AT.plusSeconds(120));
    }

    @Test
    void filtersByActiveFlagAndSearchTerm() {
        projection.on(createdEvent());
        projection.on(new CustomerCreatedEvent(
                UUID.randomUUID(),
                CREATED_AT.plusSeconds(10),
                "customer-2",
                "Bob Stone",
                "Other address",
                "bob@example.com",
                "+212600000002"));
        projection.on(new CustomerDeactivatedEvent(
                UUID.randomUUID(), CREATED_AT.plusSeconds(30), "customer-2"));

        List<CustomerView> active = repository.search(true, null);
        List<CustomerView> inactive = repository.search(false, null);
        List<CustomerView> search = repository.search(null, "alice");

        assertThat(active).extracting(CustomerView::getCustomerId).containsExactly("customer-1");
        assertThat(inactive).extracting(CustomerView::getCustomerId).containsExactly("customer-2");
        assertThat(search).extracting(CustomerView::getCustomerId).containsExactly("customer-1");
    }

    private CustomerCreatedEvent createdEvent() {
        return new CustomerCreatedEvent(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                CREATED_AT,
                "customer-1",
                "Alice Martin",
                "12 rue des Fleurs, Casablanca",
                "alice@example.com",
                "+212600000001");
    }
}
