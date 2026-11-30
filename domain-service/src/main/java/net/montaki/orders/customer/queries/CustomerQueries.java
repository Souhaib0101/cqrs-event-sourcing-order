package net.montaki.orders.customer.queries;

public final class CustomerQueries {
    private CustomerQueries() {
    }

    public record CustomerView(String id, String name, String address, String email, String phone) {
    }

    public record GetCustomerQuery(String id) {
    }

    public record GetAllCustomersQuery() {
    }
}
