package com.enset.ordermanagement.inventory.domain;

import com.enset.ordermanagement.inventory.command.CreateCategoryCommand;
import com.enset.ordermanagement.inventory.command.UpdateCategoryCommand;
import com.enset.ordermanagement.inventory.event.CategoryCreatedEvent;
import com.enset.ordermanagement.inventory.event.CategoryUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Event-sourced product category aggregate.
 */
@Aggregate
public class CategoryAggregate {

    @AggregateIdentifier
    private String categoryId;
    private String name;
    private String description;

    protected CategoryAggregate() {
    }

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand command) {
        String categoryId = InventoryValidation.requiredText(command.categoryId(), "Category ID");
        String name = InventoryValidation.requiredText(command.name(), "Category name");
        String description = InventoryValidation.requiredText(command.description(), "Category description");

        apply(new CategoryCreatedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                categoryId,
                name,
                description));
    }

    @CommandHandler
    public void handle(UpdateCategoryCommand command) {
        String name = InventoryValidation.requiredText(command.name(), "Category name");
        String description = InventoryValidation.requiredText(command.description(), "Category description");

        apply(new CategoryUpdatedEvent(
                InventoryValidation.eventId(command.eventId()),
                InventoryValidation.occurredAt(command.occurredAt()),
                categoryId,
                name,
                description));
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent event) {
        this.categoryId = event.categoryId();
        this.name = event.name();
        this.description = event.description();
    }

    @EventSourcingHandler
    public void on(CategoryUpdatedEvent event) {
        this.name = event.name();
        this.description = event.description();
    }
}
