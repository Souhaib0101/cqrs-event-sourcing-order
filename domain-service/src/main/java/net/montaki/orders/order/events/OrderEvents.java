package net.montaki.orders.order.events;

import net.montaki.orders.order.OrderModels.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderEvents {
    private OrderEvents() {
    }

    public record OrderCreatedEvent(String id, String customerId, Instant orderedAt, LocalDate deliveryDate,
                                    String deliveryAddress, List<OrderLine> lines, BigDecimal total) {
    }

    public record OrderStatusChangedEvent(String id, OrderStatus status) {
    }
}
