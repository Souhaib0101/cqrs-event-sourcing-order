package net.montaki.orders.customer.commands;

import jakarta.validation.Valid;
import net.montaki.orders.common.Messages;
import net.montaki.orders.common.ReadResponses;
import net.montaki.orders.common.ReadResponses.Accepted;
import net.montaki.orders.customer.commands.CustomerCommands.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static net.montaki.orders.common.DomainRules.id;
import static net.montaki.orders.common.DomainRules.newId;

@Profile("customer-command")
@RestController
@RequestMapping(CustomerCommandRestController.PATH)
class CustomerCommandRestController {
    static final String PATH = "/api/customers";
    private final Messages messages;

    CustomerCommandRestController(Messages messages) {
        this.messages = messages;
    }

    @PostMapping
    ResponseEntity<Accepted> create(@Valid @RequestBody Contact contact) {
        var customerId = newId();
        messages.send(new CreateCustomerCommand(customerId, contact));
        return ReadResponses.accepted(PATH, customerId);
    }

    @PutMapping("/{id}")
    ResponseEntity<Accepted> update(@PathVariable String id, @Valid @RequestBody Contact contact) {
        messages.send(new UpdateCustomerCommand(id(id), contact));
        return ReadResponses.accepted(PATH, id);
    }
}
