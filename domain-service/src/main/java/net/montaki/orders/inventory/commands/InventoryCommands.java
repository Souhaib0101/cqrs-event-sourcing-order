package net.montaki.orders.inventory.commands;

import jakarta.validation.constraints.*;
import net.montaki.orders.inventory.InventoryModels.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;

public final class InventoryCommands {
    private InventoryCommands() {
    }

    public record CategoryData(@NotBlank @Size(max = 120) String name,
                               @NotBlank @Size(max = 500) String description) {
    }

    public record ProductData(@NotBlank String categoryId, @NotBlank @Size(max = 120) String name,
                              @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 2) BigDecimal price,
                              @NotNull @PositiveOrZero Integer stock, @NotNull ProductStatus status) {
    }

    public record CreateCategoryCommand(@TargetAggregateIdentifier String id, CategoryData data) {
    }

    public record CreateProductCommand(@TargetAggregateIdentifier String id, ProductData data) {
    }

    public record UpdateProductCommand(@TargetAggregateIdentifier String id, ProductData data) {
    }
}
