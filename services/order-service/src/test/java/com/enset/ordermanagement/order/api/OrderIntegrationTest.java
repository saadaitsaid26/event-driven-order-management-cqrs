package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.client.CustomerClient;
import com.enset.ordermanagement.order.client.InventoryClient;
import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.query.OrderSummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:order_it;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "axon.axonserver.enabled=false",
        "app.kafka.publishing-enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderSummaryRepository summaryRepository;

    @MockitoBean
    private CustomerClient customerClient;

    @MockitoBean
    private InventoryClient inventoryClient;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createsAddsLineAbandonsAndQueriesOrderHistory() throws Exception {
        when(customerClient.requireActiveCustomer("cust-1"))
                .thenReturn(new CustomerClient.CustomerSnapshot("cust-1", "Youssef", true));
        when(inventoryClient.requireOrderableProduct("prod-1"))
                .thenReturn(new InventoryClient.ProductSnapshot("prod-1", "Monitor", new BigDecimal("300.00"), 10, "AVAILABLE"));
        when(inventoryClient.requireOrderableProduct("prod-2"))
                .thenReturn(new InventoryClient.ProductSnapshot("prod-2", "Cable", new BigDecimal("20.00"), 10, "AVAILABLE"));

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "cust-1",
                                  "deliveryAddress": "Mohammedia",
                                  "lines": [
                                    {"productId": "prod-1", "quantity": 1, "discountPercent": 0}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String orderId = objectMapper.readTree(result.getResponse().getContentAsString()).get("orderId").asText();
        awaitOrderStatus(orderId, OrderStatus.CREATED);

        mockMvc.perform(post("/api/orders/{id}/lines", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "prod-2", "quantity": 2, "discountPercent": 0}
                                """))
                .andExpect(status().isAccepted());

        awaitLineCount(orderId, 2);

        mockMvc.perform(post("/api/orders/{id}/abandon", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Client request"}
                                """))
                .andExpect(status().isAccepted());

        awaitOrderStatus(orderId, OrderStatus.ABANDONED);

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(340.00))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.status").value("ABANDONED"));

        mockMvc.perform(get("/api/orders/{id}/history", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    private void awaitOrderStatus(String orderId, OrderStatus status) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            var found = summaryRepository.findById(orderId);
            if (found.isPresent() && found.get().getStatus() == status) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(summaryRepository.findById(orderId))
                .isPresent()
                .get()
                .satisfies(s -> assertThat(s.getStatus()).isEqualTo(status));
    }

    private void awaitLineCount(String orderId, int lineCount) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            var found = summaryRepository.findById(orderId);
            if (found.isPresent() && found.get().getLineCount() == lineCount) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(summaryRepository.findById(orderId))
                .isPresent()
                .get()
                .satisfies(s -> assertThat(s.getLineCount()).isEqualTo(lineCount));
    }
}
