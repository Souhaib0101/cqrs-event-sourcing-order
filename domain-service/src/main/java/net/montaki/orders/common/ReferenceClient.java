package net.montaki.orders.common;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@Profile({"inventory-command", "order-command"})
public class ReferenceClient {
    private final RestClient.Builder builder;

    ReferenceClient(@LoadBalanced RestClient.Builder builder) {
        this.builder = builder;
    }

    @Bean
    @LoadBalanced
    static RestClient.Builder referenceRestClientBuilder() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(4));
        return RestClient.builder().requestFactory(factory);
    }

    public <T> T get(String url, String id, Jwt user, Class<T> type, String resource) {
        try {
            var result = builder.clone().build().get().uri(url, id)
                    .headers(headers -> headers.setBearerAuth(user.getTokenValue())).retrieve().body(type);
            if (result != null) {
                return result;
            }
            throw unavailable(resource);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        resource + " not found; wait for its read projection if it was just created");
            }
            throw unavailable(resource);
        } catch (RestClientException exception) {
            throw unavailable(resource);
        }
    }

    private ResponseStatusException unavailable(String resource) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, resource + " lookup unavailable");
    }
}
