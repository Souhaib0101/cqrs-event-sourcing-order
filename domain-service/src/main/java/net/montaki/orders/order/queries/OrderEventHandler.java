package net.montaki.orders.order.queries;

import net.montaki.orders.order.OrderModels.OrderStatus;
import net.montaki.orders.order.events.OrderEvents.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;

@Component
@Profile("order-query")
@ProcessingGroup("order-projection")
class OrderEventHandler {
    private final JdbcTemplate jdbc;

    OrderEventHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @EventHandler
    void on(OrderCreatedEvent event) {
        jdbc.update("""
                INSERT INTO orders (id, customer_id, ordered_at, delivery_date, delivery_address, status, total)
                VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE id=orders.id
                """, event.id(), event.customerId(), Timestamp.from(event.orderedAt()), event.deliveryDate(),
                event.deliveryAddress(), OrderStatus.CREATED.name(), event.total());
        for (var line : event.lines()) {
            jdbc.update("""
                    INSERT INTO order_lines (id, order_id, product_id, quantity, unit_price, discount, total)
                    VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE id=order_lines.id
                    """, line.id(), event.id(), line.productId(), line.quantity(), line.unitPrice(), line.discount(), line.total());
        }
    }

    @EventHandler
    void on(OrderStatusChangedEvent event) {
        jdbc.update("UPDATE orders SET status=? WHERE id=?", event.status().name(), event.id());
    }

    @ResetHandler
    void reset() {
        jdbc.update("DELETE FROM order_lines");
        jdbc.update("DELETE FROM orders");
    }
}
