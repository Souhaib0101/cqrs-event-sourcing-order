package net.montaki.orders.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class OrderModels {
    private OrderModels() {
    }

    public enum OrderStatus {
        CREATED, ACTIVATED, ABANDONED, PREPARING, SHIPPED, DELIVERED;

        public boolean canMoveTo(OrderStatus next) {
            return switch (this) {
                case CREATED -> next == ACTIVATED || next == ABANDONED;
                case ACTIVATED -> next == PREPARING || next == ABANDONED;
                case PREPARING -> next == SHIPPED;
                case SHIPPED -> next == DELIVERED;
                case ABANDONED, DELIVERED -> false;
            };
        }
    }

    public record OrderLine(String id, String productId, int quantity, BigDecimal unitPrice,
                            BigDecimal discount, BigDecimal total) {
    }

    public record OrderSummary(String id, String customerId, Instant orderedAt, LocalDate deliveryDate,
                               String deliveryAddress, OrderStatus status, BigDecimal total) {
    }
}
