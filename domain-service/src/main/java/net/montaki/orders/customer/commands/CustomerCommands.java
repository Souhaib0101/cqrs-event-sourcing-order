package net.montaki.orders.customer.commands;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class CustomerCommands {
    private CustomerCommands() {
    }

    public record Contact(@NotBlank @Size(max = 120) String name,
                          @NotBlank @Size(max = 240) String address,
                          @NotBlank @Email @Size(max = 160) String email,
                          @NotBlank @Size(max = 32) String phone) {
    }

    public record CreateCustomerCommand(@TargetAggregateIdentifier String id, Contact contact) {
    }

    public record UpdateCustomerCommand(@TargetAggregateIdentifier String id, Contact contact) {
    }
}
