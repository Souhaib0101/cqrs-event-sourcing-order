package net.montaki.orders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Set;

@SpringBootApplication
public class DomainServiceApplication {
    private static final Set<String> ROLES = Set.of("customer-command", "customer-query",
            "inventory-command", "inventory-query", "order-command", "order-query");

    public static void main(String[] args) {
        var application = new SpringApplication(DomainServiceApplication.class);
        application.addInitializers(context -> {
            var environment = context.getEnvironment();
            var name = environment.getProperty("spring.application.name");
            var roles = Set.of(environment.getActiveProfiles()).stream().filter(ROLES::contains).toList();
            if (roles.size() != 1 || !roles.getFirst().equals(name)) {
                throw new IllegalStateException("Select one domain profile and use it as spring.application.name: " + ROLES);
            }
        });
        application.run(args);
    }
}
