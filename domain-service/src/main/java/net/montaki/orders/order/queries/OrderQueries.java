package net.montaki.orders.order.queries;

import net.montaki.orders.order.OrderModels.*;

import java.util.List;

final class OrderQueries {
    private OrderQueries() {
    }

    record OrderDetails(OrderSummary order, List<OrderLine> lines) {
    }

    record GetOrderQuery(String id) {
    }

    record GetAllOrdersQuery() {
    }
}
