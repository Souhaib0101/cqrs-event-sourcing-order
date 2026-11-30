package net.montaki.orders.common;

import org.axonframework.commandhandling.CommandExecutionException;

import java.math.BigDecimal;
import java.util.UUID;

public final class DomainRules {
    private static final BigDecimal MAX_PRICE = new BigDecimal("999999.99");

    private DomainRules() {
    }

    public static String id(String value) {
        require(value != null && value.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"), "ID must be a UUID");
        return value;
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    public static String text(String value, int max, String field) {
        require(value != null && !value.isBlank() && value.strip().length() <= max, "Invalid " + field);
        return value.strip();
    }

    public static void money(BigDecimal amount) {
        require(amount != null && amount.signum() >= 0 && amount.scale() <= 2
                && amount.compareTo(MAX_PRICE) <= 0, "Price must be between 0 and 999999.99 (two decimals)");
    }

    public static void require(boolean rule, String message) {
        if (!rule) {
            throw new IllegalArgumentException(message);
        }
    }

    public static CommandExecutionException conflict(String message) {
        return new CommandExecutionException(message, null, message);
    }
}
