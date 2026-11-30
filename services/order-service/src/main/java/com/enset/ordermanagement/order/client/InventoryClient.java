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

import java.math.BigDecimal;

/**
 * REST client validating product existence and reading authoritative pricing from Inventory-Service.
 */
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(
            RestClient.Builder builder,
            @Value("${app.clients.inventory-url:http://localhost:8082}") String inventoryServiceUrl) {
        this.restClient = builder.baseUrl(inventoryServiceUrl).build();
    }

    public ProductSnapshot requireOrderableProduct(String productId) {
        try {
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri("/api/inventory/products/{id}", productId);
            String authorization = currentAuthorizationHeader();
            if (authorization != null) {
                request = request.header(HttpHeaders.AUTHORIZATION, authorization);
            }
            ProductSnapshot snapshot = request.retrieve().body(ProductSnapshot.class);
            if (snapshot == null) {
                throw new IllegalArgumentException("Product not found: " + productId);
            }
            if ("DISCONTINUED".equalsIgnoreCase(snapshot.status())) {
                throw new IllegalStateException("Product is discontinued: " + productId);
            }
            return snapshot;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new IllegalArgumentException("Product not found: " + productId);
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException("Inventory-Service is unavailable", ex);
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

    public record ProductSnapshot(
            String productId,
            String name,
            BigDecimal price,
            int stockQuantity,
            String status) {
    }
}
