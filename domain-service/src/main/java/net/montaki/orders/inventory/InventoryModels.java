package net.montaki.orders.inventory;

import java.math.BigDecimal;

public final class InventoryModels {
    private InventoryModels() {
    }

    public enum ProductStatus {
        AVAILABLE, OUT_OF_STOCK, IN_PRODUCTION, DISCONTINUED
    }

    public record CategoryView(String id, String name, String description) {
    }

    public record ProductView(String id, String categoryId, String name, BigDecimal price,
                              int stock, ProductStatus status) {
    }
}
