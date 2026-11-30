package net.montaki.orders.inventory.commands;

import jakarta.validation.Valid;
import net.montaki.orders.common.Messages;
import net.montaki.orders.common.ReadResponses;
import net.montaki.orders.common.ReadResponses.Accepted;
import net.montaki.orders.common.ReferenceClient;
import net.montaki.orders.inventory.InventoryModels.CategoryView;
import net.montaki.orders.inventory.commands.InventoryCommands.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import static net.montaki.orders.common.DomainRules.id;
import static net.montaki.orders.common.DomainRules.newId;

@Profile("inventory-command")
@RestController
@RequestMapping("/api/inventory")
class InventoryCommandRestController {
    private final Messages messages;
    private final ReferenceClient references;

    InventoryCommandRestController(Messages messages, ReferenceClient references) {
        this.messages = messages;
        this.references = references;
    }

    @PostMapping("/categories")
    ResponseEntity<Accepted> createCategory(@Valid @RequestBody CategoryData data) {
        var categoryId = newId();
        messages.send(new CreateCategoryCommand(categoryId, data));
        return ReadResponses.accepted("/api/inventory/categories", categoryId);
    }

    @PostMapping("/products")
    ResponseEntity<Accepted> createProduct(@Valid @RequestBody ProductData data, @AuthenticationPrincipal Jwt user) {
        checkCategory(data, user);
        var productId = newId();
        messages.send(new CreateProductCommand(productId, data));
        return ReadResponses.accepted("/api/inventory/products", productId);
    }

    @PutMapping("/products/{id}")
    ResponseEntity<Accepted> updateProduct(@PathVariable String id, @Valid @RequestBody ProductData data,
                                           @AuthenticationPrincipal Jwt user) {
        id(id);
        checkCategory(data, user);
        messages.send(new UpdateProductCommand(id, data));
        return ReadResponses.accepted("/api/inventory/products", id);
    }

    private void checkCategory(ProductData data, Jwt user) {
        references.get("http://inventory-query/api/inventory/categories/{id}", id(data.categoryId()),
                user, CategoryView.class, "Category");
    }
}
