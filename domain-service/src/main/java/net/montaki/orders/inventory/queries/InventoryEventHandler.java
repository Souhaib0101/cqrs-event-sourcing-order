package net.montaki.orders.inventory.queries;

import net.montaki.orders.inventory.InventoryModels.ProductStatus;
import net.montaki.orders.inventory.events.InventoryEvents.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Profile("inventory-query")
@ProcessingGroup("inventory-projection")
class InventoryEventHandler {
    private final JdbcTemplate jdbc;

    InventoryEventHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @EventHandler
    void on(CategoryCreatedEvent event) {
        jdbc.update("""
                INSERT INTO categories (id, name, description) VALUES (?, ?, ?) AS incoming
                ON DUPLICATE KEY UPDATE name=incoming.name, description=incoming.description
                """, event.id(), event.name(), event.description());
    }

    @EventHandler
    void on(ProductCreatedEvent event) {
        upsert(event.id(), event.categoryId(), event.name(), event.price(), event.stock(), event.status());
    }

    @EventHandler
    void on(ProductUpdatedEvent event) {
        upsert(event.id(), event.categoryId(), event.name(), event.price(), event.stock(), event.status());
    }

    @ResetHandler
    void reset() {
        jdbc.update("DELETE FROM products");
        jdbc.update("DELETE FROM categories");
    }

    private void upsert(String id, String categoryId, String name, BigDecimal price, int stock, ProductStatus status) {
        jdbc.update("""
                INSERT INTO products (id, category_id, name, price, stock, status) VALUES (?, ?, ?, ?, ?, ?) AS incoming
                ON DUPLICATE KEY UPDATE category_id=incoming.category_id, name=incoming.name, price=incoming.price,
                                        stock=incoming.stock, status=incoming.status
                """, id, categoryId, name, price, stock, status.name());
    }
}
