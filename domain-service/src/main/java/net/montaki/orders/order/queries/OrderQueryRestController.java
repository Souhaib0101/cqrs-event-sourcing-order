package net.montaki.orders.order.queries;

import net.montaki.orders.common.Messages;
import net.montaki.orders.order.OrderModels.OrderSummary;
import net.montaki.orders.order.queries.OrderQueries.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static net.montaki.orders.common.DomainRules.id;

@RestController
@Profile("order-query")
@RequestMapping("/api/orders")
class OrderQueryRestController {
    private final Messages messages;

    OrderQueryRestController(Messages messages) {
        this.messages = messages;
    }

    @GetMapping
    List<OrderSummary> all() {
        return messages.list(new GetAllOrdersQuery(), OrderSummary.class);
    }

    @GetMapping("/{id}")
    ResponseEntity<OrderDetails> one(@PathVariable String id) {
        return ResponseEntity.ofNullable(messages.query(new GetOrderQuery(id(id)), OrderDetails.class));
    }
}
