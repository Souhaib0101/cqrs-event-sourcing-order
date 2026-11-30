package net.montaki.orders.order.commands;

import jakarta.validation.Valid;
import net.montaki.orders.common.Messages;
import net.montaki.orders.common.ReadResponses;
import net.montaki.orders.common.ReadResponses.Accepted;
import net.montaki.orders.common.ReferenceClient;
import net.montaki.orders.customer.queries.CustomerQueries.CustomerView;
import net.montaki.orders.inventory.InventoryModels.*;
import net.montaki.orders.order.commands.OrderCommands.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.HashSet;

import static net.montaki.orders.common.DomainRules.*;
import static net.montaki.orders.order.commands.OrderCommands.validateDeliveryDate;

@RestController
@Profile("order-command")
@RequestMapping(OrderCommandRestController.PATH)
class OrderCommandRestController {
    static final String PATH = "/api/orders";
    private final Messages messages;
    private final ReferenceClient references;

    OrderCommandRestController(Messages messages, ReferenceClient references) {
        this.messages = messages;
        this.references = references;
    }

    @PostMapping
    ResponseEntity<Accepted> create(@Valid @RequestBody CreateOrderRequest request, @AuthenticationPrincipal Jwt user) {
        var orderedAt = Instant.now();
        validateDeliveryDate(orderedAt, request.deliveryDate());
        var customerId = id(request.customerId());
        references.get("http://customer-query/api/customers/{id}", customerId, user, CustomerView.class, "Customer");

        var products = new HashSet<String>();
        var lines = request.lines().stream().map(line -> {
            var productId = id(line.productId());
            require(products.add(productId), "Product may only appear once per order");
            var product = references.get("http://inventory-query/api/inventory/products/{id}", productId,
                    user, ProductView.class, "Product");
            if (product.status() != ProductStatus.AVAILABLE || line.quantity() > product.stock()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient available stock for " + product.name());
            }
            return new PricedLine(newId(), productId, line.quantity(), product.price(), line.discount());
        }).toList();

        var orderId = newId();
        messages.send(new CreateOrderCommand(orderId, customerId, orderedAt, request.deliveryDate(),
                request.deliveryAddress(), lines));
        return ReadResponses.accepted(PATH, orderId);
    }

    @PatchMapping("/{id}/status")
    ResponseEntity<Accepted> status(@PathVariable String id, @Valid @RequestBody ChangeOrderStatusRequest request) {
        messages.send(new ChangeOrderStatusCommand(id(id), request.status()));
        return ReadResponses.accepted(PATH, id);
    }
}
