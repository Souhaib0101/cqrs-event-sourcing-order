package net.montaki.orders.customer.events;

public final class CustomerEvents {
    private CustomerEvents() {
    }

    public record CustomerCreatedEvent(String id, String name, String address, String email, String phone) {
    }

    public record CustomerUpdatedEvent(String id, String name, String address, String email, String phone) {
    }
}
