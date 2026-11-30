package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.client.CustomerClient;
import com.enset.ordermanagement.order.client.InventoryClient;
import com.enset.ordermanagement.order.configuration.SecurityConfig;
import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.query.GetOrderByIdQuery;
import com.enset.ordermanagement.order.query.ListOrdersQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseType;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({OrderCommandController.class, OrderQueryController.class})
@Import({ApiExceptionHandler.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommandGateway commandGateway;

    @MockitoBean
    private QueryGateway queryGateway;

    @MockitoBean
    private CustomerClient customerClient;

    @MockitoBean
    private InventoryClient inventoryClient;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createsOrderAfterValidatingCustomerAndProducts() throws Exception {
        when(customerClient.requireActiveCustomer("cust-1"))
                .thenReturn(new CustomerClient.CustomerSnapshot("cust-1", "Alice", true));
        when(inventoryClient.requireOrderableProduct("prod-1"))
                .thenReturn(new InventoryClient.ProductSnapshot("prod-1", "Laptop", new BigDecimal("1000.00"), 5, "AVAILABLE"));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "cust-1",
                                  "deliveryAddress": "12 rue des Fleurs",
                                  "lines": [
                                    {"productId": "prod-1", "quantity": 2, "discountPercent": 10}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"));

        verify(commandGateway).sendAndWait(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listsAndGetsOrders() throws Exception {
        Instant now = Instant.parse("2026-03-01T10:00:00Z");
        OrderSummaryResponse summary = new OrderSummaryResponse(
                "ord-1", "cust-1", "Alice",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 4), "Casablanca",
                OrderStatus.CREATED, new BigDecimal("900.00"), "EUR", 1, now);
        OrderDetailResponse detail = new OrderDetailResponse(
                "ord-1", "cust-1", "Alice",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 4), "Casablanca",
                OrderStatus.CREATED, new BigDecimal("900.00"), "EUR", null, now, now, List.of());

        when(queryGateway.query(any(ListOrdersQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(new OrderSummaryListResponse(List.of(summary))));
        when(queryGateway.query(any(GetOrderByIdQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(detail));

        mockMvc.perform(get("/api/orders").param("customerId", "cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value("ord-1"));

        mockMvc.perform(get("/api/orders/ord-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(900.00));
    }

    @Test
    void triggersLifecycleCommands() throws Exception {
        mockMvc.perform(post("/api/orders/ord-1/activate"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("ACTIVATION_REQUESTED"));

        mockMvc.perform(post("/api/orders/ord-1/prepare"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        mockMvc.perform(post("/api/orders/ord-1/ship"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("SHIPPED"));

        mockMvc.perform(post("/api/orders/ord-1/deliver"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }

    @Test
    @WithAnonymousUser
    void rejectsUnauthenticatedOrderAccess() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "INVENTORY_MANAGER")
    void forbidsOrderMutationForInventoryManager() throws Exception {
        mockMvc.perform(post("/api/orders/ord-1/activate"))
                .andExpect(status().isForbidden());
    }
}
