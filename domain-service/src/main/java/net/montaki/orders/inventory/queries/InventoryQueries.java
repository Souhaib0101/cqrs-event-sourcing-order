package net.montaki.orders.inventory.queries;

final class InventoryQueries {
    private InventoryQueries() {
    }

    record GetCategoryQuery(String id) {
    }

    record GetAllCategoriesQuery() {
    }

    record GetProductQuery(String id) {
    }

    record GetAllProductsQuery() {
    }
}
