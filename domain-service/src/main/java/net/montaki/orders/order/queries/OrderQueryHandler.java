package net.montaki.orders.order.queries;

import net.montaki.orders.order.OrderModels.*;
import net.montaki.orders.order.queries.OrderQueries.*;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@Profile("order-query")
class OrderQueryHandler {
    private static final RowMapper<OrderSummary> ORDER = (rs, n) -> new OrderSummary(rs.getString("id"),
            rs.getString("customer_id"), rs.getTimestamp("ordered_at").toInstant(), rs.getObject("delivery_date", LocalDate.class),
            rs.getString("delivery_address"), OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("total"));
    private static final RowMapper<OrderLine> LINE = (rs, n) -> new OrderLine(rs.getString("id"), rs.getString("product_id"),
            rs.getInt("quantity"), rs.getBigDecimal("unit_price"), rs.getBigDecimal("discount"), rs.getBigDecimal("total"));
    private final JdbcTemplate jdbc;

    OrderQueryHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @QueryHandler
    List<OrderSummary> handle(GetAllOrdersQuery query) {
        return jdbc.query("SELECT * FROM orders ORDER BY ordered_at DESC, id", ORDER);
    }

    @QueryHandler
    OrderDetails handle(GetOrderQuery query) {
        return jdbc.query("SELECT * FROM orders WHERE id=?", ORDER, query.id()).stream().findFirst()
                .map(order -> new OrderDetails(order,
                        jdbc.query("SELECT * FROM order_lines WHERE order_id=? ORDER BY id", LINE, order.id())))
                .orElse(null);
    }
}
