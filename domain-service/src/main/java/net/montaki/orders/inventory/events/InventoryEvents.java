package net.montaki.orders.inventory.events;

import net.montaki.orders.inventory.InventoryModels.ProductStatus;

import java.math.BigDecimal;

public final class InventoryEvents {
    private InventoryEvents() {
    }

    public record CategoryCreatedEvent(String id, String name, String description) {
    }

    public record ProductCreatedEvent(String id, String categoryId, String name, BigDecimal price,
                                      int stock, ProductStatus status) {
    }

    public record ProductUpdatedEvent(String id, String categoryId, String name, BigDecimal price,
                                      int stock, ProductStatus status) {
    }
}
