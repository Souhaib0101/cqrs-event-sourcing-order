package net.montaki.orders;

import net.montaki.orders.order.OrderModels.*;
import net.montaki.orders.order.commands.OrderAggregate;
import net.montaki.orders.order.commands.OrderCommands.*;
import net.montaki.orders.order.events.OrderEvents.*;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

class OrderAggregateTest {
    private static final String ID = "867615f4-0208-4d7b-bc76-39cb4ab759e2";
    private static final String CUSTOMER = "7a4b59dd-8b86-4db5-86cc-b607747f73b7";
    private static final String LINE = "c56a7eb7-ad4e-476a-a855-6ca683511bf4";
    private static final String PRODUCT = "f2c60104-2094-4c69-b386-03e826798c0e";
    private static final Instant ORDERED_AT = Instant.parse("2026-03-01T12:00:00Z");
    private static final LocalDate DELIVERY = LocalDate.parse("2026-03-03");
    private static final BigDecimal UNIT_PRICE = new BigDecimal("19.99");
    private static final BigDecimal DISCOUNT = new BigDecimal("10.00");
    private static final BigDecimal TOTAL = new BigDecimal("53.97");
    private final AggregateTestFixture<OrderAggregate> fixture = new AggregateTestFixture<>(OrderAggregate.class);

    @Test
    void snapshotsPricesAndRoundsAfterApplyingTheLineDiscount() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(ID, CUSTOMER, ORDERED_AT, DELIVERY, " Rabat ",
                        List.of(new PricedLine(LINE, PRODUCT, 3, UNIT_PRICE, DISCOUNT))))
                .expectSuccessfulHandlerExecution().expectEvents(created());
    }

    @Test
    void rejectsDeliveryBeforeOrderDate() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(ID, CUSTOMER, ORDERED_AT, LocalDate.parse("2026-02-28"), "Rabat",
                        List.of(new PricedLine(LINE, PRODUCT, 3, UNIT_PRICE, DISCOUNT))))
                .expectException(IllegalArgumentException.class).expectNoEvents();
    }

    @Test
    void replaysOrderHistoryBeforeAllowingDelivery() {
        fixture.given(created(), new OrderStatusChangedEvent(ID, OrderStatus.ACTIVATED),
                        new OrderStatusChangedEvent(ID, OrderStatus.PREPARING), new OrderStatusChangedEvent(ID, OrderStatus.SHIPPED))
                .when(new ChangeOrderStatusCommand(ID, OrderStatus.DELIVERED))
                .expectSuccessfulHandlerExecution().expectEvents(new OrderStatusChangedEvent(ID, OrderStatus.DELIVERED));
    }

    @Test
    void rejectsShippingBeforePreparation() {
        fixture.given(created(), new OrderStatusChangedEvent(ID, OrderStatus.ACTIVATED))
                .when(new ChangeOrderStatusCommand(ID, OrderStatus.SHIPPED))
                .expectException(CommandExecutionException.class).expectNoEvents();
    }

    private OrderCreatedEvent created() {
        return new OrderCreatedEvent(ID, CUSTOMER, ORDERED_AT, DELIVERY, "Rabat",
                List.of(new OrderLine(LINE, PRODUCT, 3, UNIT_PRICE, DISCOUNT, TOTAL)), TOTAL);
    }
}
