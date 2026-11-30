package net.montaki.orders.order.commands;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import net.montaki.orders.order.OrderModels.OrderStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static net.montaki.orders.common.DomainRules.require;

public final class OrderCommands {
    private OrderCommands() {
    }

    public record CreateOrderRequest(@NotBlank String customerId, @NotNull LocalDate deliveryDate,
                                     @NotBlank @Size(max = 240) String deliveryAddress,
                                     @NotEmpty @Size(max = 20) List<@NotNull @Valid RequestedLine> lines) {
    }

    public record RequestedLine(@NotBlank String productId, @NotNull @Min(1) @Max(10000) Integer quantity,
                                @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2)
                                BigDecimal discount) {
    }

    public record PricedLine(String id, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) {
    }

    public record CreateOrderCommand(@TargetAggregateIdentifier String id, String customerId, Instant orderedAt,
                                     LocalDate deliveryDate, String deliveryAddress, List<PricedLine> lines) {
    }

    public record ChangeOrderStatusRequest(@NotNull OrderStatus status) {
    }

    public record ChangeOrderStatusCommand(@TargetAggregateIdentifier String id, OrderStatus status) {
    }

    static void validateDeliveryDate(Instant orderedAt, LocalDate deliveryDate) {
        require(orderedAt != null && deliveryDate != null
                        && !deliveryDate.isBefore(orderedAt.atOffset(ZoneOffset.UTC).toLocalDate()),
                "Delivery date cannot precede the order date (UTC)");
    }
}
