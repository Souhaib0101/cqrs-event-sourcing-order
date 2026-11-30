package net.montaki.orders.order.commands;

import net.montaki.orders.order.OrderModels.OrderLine;
import net.montaki.orders.order.OrderModels.OrderStatus;
import net.montaki.orders.order.commands.OrderCommands.*;
import net.montaki.orders.order.events.OrderEvents.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;
import java.util.HashSet;

import static net.montaki.orders.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@Profile("order-command")
public class OrderAggregate {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    @AggregateIdentifier
    private String id;
    private OrderStatus status;

    protected OrderAggregate() {
    }

    @CommandHandler
    public OrderAggregate(CreateOrderCommand command) {
        require(command.orderedAt() != null && command.deliveryDate() != null
                        && !command.deliveryDate().isBefore(command.orderedAt().atOffset(ZoneOffset.UTC).toLocalDate()),
                "Delivery date cannot precede the order date (UTC)");
        require(command.lines() != null && !command.lines().isEmpty() && command.lines().size() <= 20,
                "An order must include between 1 and 20 lines");
        var seenProducts = new HashSet<String>();
        var seenLines = new HashSet<String>();
        var lines = command.lines().stream().map(line -> {
            require(line != null, "Missing order line");
            require(seenProducts.add(id(line.productId())), "Product may only appear once per order");
            require(seenLines.add(id(line.id())), "Duplicate order line ID");
            return price(line);
        }).toList();
        var total = lines.stream().map(OrderLine::total).reduce(new BigDecimal("0.00"), BigDecimal::add);
        apply(new OrderCreatedEvent(id(command.id()), id(command.customerId()), command.orderedAt(),
                command.deliveryDate(), text(command.deliveryAddress(), 240, "delivery address"), lines, total));
    }

    @CommandHandler
    public void handle(ChangeOrderStatusCommand command) {
        if (command.status() == status) {
            return;
        }
        if (!status.canMoveTo(command.status())) {
            throw conflict("Cannot move order from " + status + " to " + command.status());
        }
        apply(new OrderStatusChangedEvent(id, command.status()));
    }

    @EventSourcingHandler
    public void on(OrderCreatedEvent event) {
        id = event.id();
        status = OrderStatus.CREATED;
    }

    @EventSourcingHandler
    public void on(OrderStatusChangedEvent event) {
        status = event.status();
    }

    private OrderLine price(PricedLine line) {
        require(line.quantity() >= 1 && line.quantity() <= 10_000, "Invalid quantity");
        money(line.unitPrice());
        var discount = line.discount() == null ? BigDecimal.ZERO : line.discount();
        require(discount.signum() >= 0 && discount.compareTo(ONE_HUNDRED) <= 0 && discount.scale() <= 2,
                "Discount must be a percentage between 0 and 100 (two decimals)");
        var unit = line.unitPrice().setScale(2);
        var total = unit.multiply(BigDecimal.valueOf(line.quantity()))
                .multiply(ONE_HUNDRED.subtract(discount).movePointLeft(2)).setScale(2, RoundingMode.HALF_UP);
        return new OrderLine(line.id(), line.productId(), line.quantity(), unit, discount.setScale(2), total);
    }
}
