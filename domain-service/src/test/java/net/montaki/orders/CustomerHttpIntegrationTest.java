package net.montaki.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.axonframework.eventsourcing.eventstore.EventStorageEngine;
import org.axonframework.eventsourcing.eventstore.inmemory.InMemoryEventStorageEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.application.name=customer-query",
        "spring.cloud.config.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "axon.axonserver.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:customers;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@ActiveProfiles({"customer-command", "customer-query"}) // Only the test runs both sides in one JVM.
@AutoConfigureMockMvc
@Import(CustomerHttpIntegrationTest.EmbeddedEventStore.class)
class CustomerHttpIntegrationTest {
    private static final String PATH = "/api/customers";
    private static final String CONTACT = """
            {"name":"Amal","address":"Rabat","email":"amal@example.test","phone":"0600000001"}
            """;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void authenticatesWritesAndReadsAndProjectsCustomerChanges() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).header("Authorization", "Bearer not-a-jwt")).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(CONTACT)).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).with(jwt()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(PATH + "/00000000-0000-0000-0000-000000000001").with(jwt())).andExpect(status().isNotFound());

        var accepted = mvc.perform(post(PATH).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(CONTACT))
                .andExpect(status().isAccepted()).andReturn().getResponse();
        var id = json.readTree(accepted.getContentAsString()).get("id").asText();
        var location = PATH + "/" + id;
        assertThat(accepted.getHeader("Location")).isEqualTo(location);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> mvc.perform(get(location).with(jwt()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.address").value("Rabat")));
        mvc.perform(put(location).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(CONTACT.replace("Rabat", "Casa")))
                .andExpect(status().isAccepted());
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> mvc.perform(get(PATH).with(jwt()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].address").value("Casa")));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class EmbeddedEventStore {
        @Bean
        EventStorageEngine eventStorageEngine() {
            return new InMemoryEventStorageEngine();
        }
    }
}
