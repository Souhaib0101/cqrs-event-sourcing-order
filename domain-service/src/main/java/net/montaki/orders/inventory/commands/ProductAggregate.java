package net.montaki.orders.inventory.commands;

import net.montaki.orders.inventory.InventoryModels.ProductStatus;
import net.montaki.orders.inventory.commands.InventoryCommands.*;
import net.montaki.orders.inventory.events.InventoryEvents.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.springframework.context.annotation.Profile;

import static net.montaki.orders.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@Profile("inventory-command")
public class ProductAggregate {
    @AggregateIdentifier
    private String id;
    private ProductData data;

    protected ProductAggregate() {
    }

    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        var product = normalize(command.data());
        apply(new ProductCreatedEvent(id(command.id()), product.categoryId(), product.name(),
                product.price(), product.stock(), product.status()));
    }

    @CommandHandler
    public void handle(UpdateProductCommand command) {
        var product = normalize(command.data());
        if (!product.equals(data)) {
            apply(new ProductUpdatedEvent(id, product.categoryId(), product.name(), product.price(),
                    product.stock(), product.status()));
        }
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        id = event.id();
        data = new ProductData(event.categoryId(), event.name(), event.price(), event.stock(), event.status());
    }

    @EventSourcingHandler
    public void on(ProductUpdatedEvent event) {
        data = new ProductData(event.categoryId(), event.name(), event.price(), event.stock(), event.status());
    }

    private ProductData normalize(ProductData product) {
        require(product != null, "Product data is required");
        money(product.price());
        require(product.stock() != null && product.stock() >= 0 && product.status() != null, "Invalid stock or status");
        require(product.status() != ProductStatus.AVAILABLE || product.stock() > 0, "Available products need stock");
        require(product.status() != ProductStatus.OUT_OF_STOCK || product.stock() == 0, "Stock must be zero for out-of-stock products");
        return new ProductData(id(product.categoryId()), text(product.name(), 120, "name"), product.price().setScale(2),
                product.stock(), product.status());
    }
}
