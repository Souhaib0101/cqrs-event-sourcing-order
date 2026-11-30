package net.montaki.orders.inventory.queries;

import net.montaki.orders.common.Messages;
import net.montaki.orders.inventory.InventoryModels.*;
import net.montaki.orders.inventory.queries.InventoryQueries.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static net.montaki.orders.common.DomainRules.id;

@RestController
@Profile("inventory-query")
@RequestMapping("/api/inventory")
class InventoryQueryRestController {
    private final Messages messages;

    InventoryQueryRestController(Messages messages) {
        this.messages = messages;
    }

    @GetMapping("/categories")
    List<CategoryView> categories() {
        return messages.list(new GetAllCategoriesQuery(), CategoryView.class);
    }

    @GetMapping("/categories/{id}")
    ResponseEntity<CategoryView> category(@PathVariable String id) {
        return ResponseEntity.ofNullable(messages.query(new GetCategoryQuery(id(id)), CategoryView.class));
    }

    @GetMapping("/products")
    List<ProductView> products() {
        return messages.list(new GetAllProductsQuery(), ProductView.class);
    }

    @GetMapping("/products/{id}")
    ResponseEntity<ProductView> product(@PathVariable String id) {
        return ResponseEntity.ofNullable(messages.query(new GetProductQuery(id(id)), ProductView.class));
    }
}
