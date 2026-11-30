package com.enset.ordermanagement.inventory.domain;

import com.enset.ordermanagement.inventory.command.CreateCategoryCommand;
import com.enset.ordermanagement.inventory.command.UpdateCategoryCommand;
import com.enset.ordermanagement.inventory.event.CategoryCreatedEvent;
import com.enset.ordermanagement.inventory.event.CategoryUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

class CategoryAggregateTest {

    private static final String CATEGORY_ID = "cat-1";
    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant OCCURRED_AT = Instant.parse("2026-02-01T09:00:00Z");

    private AggregateTestFixture<CategoryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CategoryAggregate.class);
    }

    @Test
    void createsCategory() {
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand(EVENT_ID, OCCURRED_AT, CATEGORY_ID, "Electronics", "Devices and laptops"))
                .expectEvents(new CategoryCreatedEvent(EVENT_ID, OCCURRED_AT, CATEGORY_ID, "Electronics", "Devices and laptops"));
    }

    @Test
    void updatesCategory() {
        UUID updateEventId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        fixture.given(new CategoryCreatedEvent(EVENT_ID, OCCURRED_AT, CATEGORY_ID, "Electronics", "Devices"))
                .when(new UpdateCategoryCommand(updateEventId, OCCURRED_AT.plusSeconds(30), CATEGORY_ID, "IT Hardware", "Computers and peripherals"))
                .expectEvents(new CategoryUpdatedEvent(updateEventId, OCCURRED_AT.plusSeconds(30), CATEGORY_ID, "IT Hardware", "Computers and peripherals"));
    }

    @Test
    void rejectsBlankCategoryName() {
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand(EVENT_ID, OCCURRED_AT, CATEGORY_ID, "   ", "Description"))
                .expectException(IllegalArgumentException.class);
    }
}
