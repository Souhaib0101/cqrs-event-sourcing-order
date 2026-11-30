package net.montaki.orders.customer.queries;

import net.montaki.orders.customer.queries.CustomerQueries.*;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("customer-query")
class CustomerQueryHandler {
    private static final RowMapper<CustomerView> ROW = (rs, n) -> new CustomerView(rs.getString("id"),
            rs.getString("name"), rs.getString("address"), rs.getString("email"), rs.getString("phone"));
    private final JdbcTemplate jdbc;

    CustomerQueryHandler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @QueryHandler
    List<CustomerView> handle(GetAllCustomersQuery query) {
        return jdbc.query("SELECT * FROM customers ORDER BY name, id", ROW);
    }

    @QueryHandler
    CustomerView handle(GetCustomerQuery query) {
        return jdbc.query("SELECT * FROM customers WHERE id=?", ROW, query.id()).stream().findFirst().orElse(null);
    }
}
