package net.montaki.orders;

import net.montaki.orders.customer.commands.CustomerAggregate;
import net.montaki.orders.customer.commands.CustomerCommands.*;
import net.montaki.orders.customer.events.CustomerEvents.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

class CustomerAggregateTest {
    private static final String ID = "d3ac9d63-a71f-4ddb-a194-93ca5d70b530";
    private final AggregateTestFixture<CustomerAggregate> fixture = new AggregateTestFixture<>(CustomerAggregate.class);

    @Test
    void recordsChangesToCustomerContact() {
        fixture.given(new CustomerCreatedEvent(ID, "Amal", "Rabat", "amal@example.test", "0600000001"))
                .when(new UpdateCustomerCommand(ID, new Contact(" Amal ", "Salé", "amal@example.test", "0600000001")))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CustomerUpdatedEvent(ID, "Amal", "Salé", "amal@example.test", "0600000001"));
    }

    @Test
    void unchangedContactDoesNotCreateAnEvent() {
        fixture.given(new CustomerCreatedEvent(ID, "Amal", "Rabat", "amal@example.test", "0600000001"))
                .when(new UpdateCustomerCommand(ID, new Contact("Amal", "Rabat", "amal@example.test", "0600000001")))
                .expectSuccessfulHandlerExecution().expectNoEvents();
    }
}
