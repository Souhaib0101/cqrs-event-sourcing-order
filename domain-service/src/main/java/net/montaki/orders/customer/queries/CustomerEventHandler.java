package net.montaki.orders.customer.queries;

import net.montaki.orders.customer.events.CustomerEvents.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("customer-query")
@ProcessingGroup("customer-projection")
class CustomerEventHandler {
    private final JdbcTemplate jdbc;

    CustomerEventHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @EventHandler
    void on(CustomerCreatedEvent event) {
        upsert(event.id(), event.name(), event.address(), event.email(), event.phone());
    }

    @EventHandler
    void on(CustomerUpdatedEvent event) {
        upsert(event.id(), event.name(), event.address(), event.email(), event.phone());
    }

    @ResetHandler
    void reset() {
        jdbc.update("DELETE FROM customers");
    }

    private void upsert(String id, String name, String address, String email, String phone) {
        jdbc.update("""
                INSERT INTO customers (id, name, address, email, phone) VALUES (?, ?, ?, ?, ?) AS incoming
                ON DUPLICATE KEY UPDATE name=incoming.name, address=incoming.address, email=incoming.email, phone=incoming.phone
                """, id, name, address, email, phone);
    }
}
