package com.enset.ordermanagement.customer.api;

import com.enset.ordermanagement.customer.configuration.SecurityConfig;
import com.enset.ordermanagement.customer.query.GetCustomerByIdQuery;
import com.enset.ordermanagement.customer.query.ListCustomersQuery;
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

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CustomerCommandController.class, CustomerQueryController.class})
@Import({ApiExceptionHandler.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommandGateway commandGateway;

    @MockitoBean
    private QueryGateway queryGateway;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @SuppressWarnings("unchecked")
    void listsCustomers() throws Exception {
        when(queryGateway.query(any(ListCustomersQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(new CustomerListResponse(List.of(customerResponse()))));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value("customer-1"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsCustomerById() throws Exception {
        when(queryGateway.query(any(GetCustomerByIdQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(customerResponse()));

        mockMvc.perform(get("/api/customers/customer-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Martin"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsNotFoundForUnknownCustomer() throws Exception {
        CompletableFuture<Object> failed = new CompletableFuture<>();
        failed.completeExceptionally(new CustomerNotFoundException("missing"));
        when(queryGateway.query(any(GetCustomerByIdQuery.class), any(ResponseType.class)))
                .thenReturn(failed);

        mockMvc.perform(get("/api/customers/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createsCustomer() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Martin",
                                  "address": "12 rue des Fleurs, Casablanca",
                                  "email": "alice@example.com",
                                  "phone": "+212600000001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.customerId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("CREATED"));

        verify(commandGateway).sendAndWait(any());
    }

    @Test
    void rejectsInvalidCreateRequest() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "address": "Address", "email": "bad", "phone": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesCustomer() throws Exception {
        mockMvc.perform(put("/api/customers/customer-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Dupont",
                                  "address": "New address",
                                  "email": "alice.dupont@example.com",
                                  "phone": "+212600000002"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("UPDATED"));
    }

    @Test
    void deactivatesCustomer() throws Exception {
        mockMvc.perform(delete("/api/customers/customer-1"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("DEACTIVATED"));
    }

    @Test
    @WithAnonymousUser
    void rejectsUnauthenticatedAccess() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void forbidsCustomerMutationForReadOnlyUser() throws Exception {
        mockMvc.perform(delete("/api/customers/customer-1"))
                .andExpect(status().isForbidden());
    }

    private CustomerResponse customerResponse() {
        Instant timestamp = Instant.parse("2026-01-15T10:15:30Z");
        return new CustomerResponse(
                "customer-1",
                "Alice Martin",
                "12 rue des Fleurs, Casablanca",
                "alice@example.com",
                "+212600000001",
                true,
                timestamp,
                timestamp);
    }
}
