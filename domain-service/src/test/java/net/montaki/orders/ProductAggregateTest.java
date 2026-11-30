package net.montaki.orders;

import net.montaki.orders.inventory.InventoryModels.ProductStatus;
import net.montaki.orders.inventory.commands.InventoryCommands.*;
import net.montaki.orders.inventory.commands.ProductAggregate;
import net.montaki.orders.inventory.events.InventoryEvents.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

class ProductAggregateTest {
    private static final String ID = "f9a52029-243d-4744-9aa9-82d317491cd8";
    private static final String CATEGORY = "ac9d4b70-5829-4302-adc0-b15faba26ab5";
    private final AggregateTestFixture<ProductAggregate> fixture = new AggregateTestFixture<>(ProductAggregate.class);

    @Test
    void availableProductCannotHaveZeroStock() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(ID, new ProductData(CATEGORY, "Table", BigDecimal.TEN, 0, ProductStatus.AVAILABLE)))
                .expectException(IllegalArgumentException.class).expectNoEvents();
    }

    @Test
    void recordsStockAndStatusTogether() {
        var price = new BigDecimal("40.00");
        fixture.given(new ProductCreatedEvent(ID, CATEGORY, "Table", price, 3, ProductStatus.AVAILABLE))
                .when(new UpdateProductCommand(ID, new ProductData(CATEGORY, "Table", price, 0, ProductStatus.OUT_OF_STOCK)))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new ProductUpdatedEvent(ID, CATEGORY, "Table", price, 0, ProductStatus.OUT_OF_STOCK));
    }
}
