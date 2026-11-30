package net.montaki.orders.customer.commands;

import net.montaki.orders.customer.commands.CustomerCommands.*;
import net.montaki.orders.customer.events.CustomerEvents.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.springframework.context.annotation.Profile;

import static net.montaki.orders.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@Profile("customer-command")
public class CustomerAggregate {
    @AggregateIdentifier
    private String id;
    private Contact contact;

    protected CustomerAggregate() {
    }

    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand command) {
        var data = normalize(command.contact());
        apply(new CustomerCreatedEvent(id(command.id()), data.name(), data.address(), data.email(), data.phone()));
    }

    @CommandHandler
    public void handle(UpdateCustomerCommand command) {
        var data = normalize(command.contact());
        if (!data.equals(contact)) {
            apply(new CustomerUpdatedEvent(id, data.name(), data.address(), data.email(), data.phone()));
        }
    }

    @EventSourcingHandler
    public void on(CustomerCreatedEvent event) {
        id = event.id();
        contact = new Contact(event.name(), event.address(), event.email(), event.phone());
    }

    @EventSourcingHandler
    public void on(CustomerUpdatedEvent event) {
        contact = new Contact(event.name(), event.address(), event.email(), event.phone());
    }

    private Contact normalize(Contact data) {
        require(data != null, "Contact is required");
        return new Contact(text(data.name(), 120, "name"), text(data.address(), 240, "address"),
                text(data.email(), 160, "email"), text(data.phone(), 32, "phone"));
    }
}
