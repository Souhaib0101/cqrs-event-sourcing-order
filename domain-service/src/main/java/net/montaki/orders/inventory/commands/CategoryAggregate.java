package net.montaki.orders.inventory.commands;

import net.montaki.orders.inventory.commands.InventoryCommands.CreateCategoryCommand;
import net.montaki.orders.inventory.events.InventoryEvents.CategoryCreatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.springframework.context.annotation.Profile;

import static net.montaki.orders.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@Profile("inventory-command")
public class CategoryAggregate {
    @AggregateIdentifier
    private String id;

    protected CategoryAggregate() {
    }

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand command) {
        require(command.data() != null, "Category data is required");
        apply(new CategoryCreatedEvent(id(command.id()), text(command.data().name(), 120, "name"),
                text(command.data().description(), 500, "description")));
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent event) {
        id = event.id();
    }
}
