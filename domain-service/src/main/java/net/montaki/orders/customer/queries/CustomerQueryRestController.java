package net.montaki.orders.customer.queries;

import net.montaki.orders.common.Messages;
import net.montaki.orders.customer.queries.CustomerQueries.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static net.montaki.orders.common.DomainRules.id;

@RestController
@Profile("customer-query")
@RequestMapping("/api/customers")
class CustomerQueryRestController {
    private final Messages messages;

    CustomerQueryRestController(Messages messages) {
        this.messages = messages;
    }

    @GetMapping
    List<CustomerView> all() {
        return messages.list(new GetAllCustomersQuery(), CustomerView.class);
    }

    @GetMapping("/{id}")
    ResponseEntity<CustomerView> one(@PathVariable String id) {
        var customer = messages.query(new GetCustomerQuery(id(id)), CustomerView.class);
        return ResponseEntity.ofNullable(customer);
    }
}
