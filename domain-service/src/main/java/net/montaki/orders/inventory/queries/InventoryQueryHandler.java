package net.montaki.orders.inventory.queries;

import net.montaki.orders.inventory.InventoryModels.*;
import net.montaki.orders.inventory.queries.InventoryQueries.*;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("inventory-query")
class InventoryQueryHandler {
    private static final RowMapper<CategoryView> CATEGORY = (rs, n) -> new CategoryView(rs.getString("id"),
            rs.getString("name"), rs.getString("description"));
    private static final RowMapper<ProductView> PRODUCT = (rs, n) -> new ProductView(rs.getString("id"),
            rs.getString("category_id"), rs.getString("name"), rs.getBigDecimal("price"), rs.getInt("stock"),
            ProductStatus.valueOf(rs.getString("status")));
    private final JdbcTemplate jdbc;

    InventoryQueryHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @QueryHandler
    List<CategoryView> handle(GetAllCategoriesQuery query) {
        return jdbc.query("SELECT * FROM categories ORDER BY name, id", CATEGORY);
    }

    @QueryHandler
    CategoryView handle(GetCategoryQuery query) {
        return jdbc.query("SELECT * FROM categories WHERE id=?", CATEGORY, query.id()).stream().findFirst().orElse(null);
    }

    @QueryHandler
    List<ProductView> handle(GetAllProductsQuery query) {
        return jdbc.query("SELECT * FROM products ORDER BY name, id", PRODUCT);
    }

    @QueryHandler
    ProductView handle(GetProductQuery query) {
        return jdbc.query("SELECT * FROM products WHERE id=?", PRODUCT, query.id()).stream().findFirst().orElse(null);
    }
}
