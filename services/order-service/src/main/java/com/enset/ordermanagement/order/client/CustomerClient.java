package com.enset.ordermanagement.order.client;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * REST client validating customer existence and active status against Customer-Service.
 */
@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(
            RestClient.Builder builder,
            @Value("${app.clients.customer-url:http://localhost:8081}") String customerServiceUrl) {
        this.restClient = builder.baseUrl(customerServiceUrl).build();
    }

    public CustomerSnapshot requireActiveCustomer(String customerId) {
        try {
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri("/api/customers/{id}", customerId);
            String authorization = currentAuthorizationHeader();
            if (authorization != null) {
                request = request.header(HttpHeaders.AUTHORIZATION, authorization);
            }
            CustomerSnapshot snapshot = request.retrieve().body(CustomerSnapshot.class);
            if (snapshot == null) {
                throw new IllegalArgumentException("Customer not found: " + customerId);
            }
            if (!snapshot.active()) {
                throw new IllegalStateException("Customer is deactivated: " + customerId);
            }
            return snapshot;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new IllegalArgumentException("Customer not found: " + customerId);
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException("Customer-Service is unavailable", ex);
        }
    }

    private String currentAuthorizationHeader() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null && !auth.isBlank()) {
                return auth;
            }
        }
        return null;
    }

    public record CustomerSnapshot(String customerId, String name, boolean active) {
    }
}
