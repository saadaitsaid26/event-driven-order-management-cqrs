package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.query.CategoryRepository;
import com.enset.ordermanagement.inventory.query.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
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

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory_it;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "axon.axonserver.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class InventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void executesCategoryAndProductCqrsLifecycle() throws Exception {
        MvcResult catResult = mockMvc.perform(post("/api/inventory/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Office", "description": "Office equipment"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String categoryId = objectMapper.readTree(catResult.getResponse().getContentAsString()).get("id").asText();
        awaitCategory(categoryId);

        MvcResult prodResult = mockMvc.perform(post("/api/inventory/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "name": "Ergonomic Chair",
                                  "price": 320.00,
                                  "stockQuantity": 4
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();

        String productId = objectMapper.readTree(prodResult.getResponse().getContentAsString()).get("id").asText();
        awaitProductStock(productId, 4, ProductStatus.AVAILABLE);

        mockMvc.perform(patch("/api/inventory/products/{id}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"delta": -4, "reason": "Full allocation"}
                                """))
                .andExpect(status().isAccepted());

        awaitProductStock(productId, 0, ProductStatus.OUT_OF_STOCK);

        mockMvc.perform(get("/api/inventory/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Office"))
                .andExpect(jsonPath("$.stockQuantity").value(0))
                .andExpect(jsonPath("$.status").value("OUT_OF_STOCK"));
    }

    private void awaitCategory(String categoryId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            if (categoryRepository.findById(categoryId).isPresent()) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(categoryRepository.findById(categoryId)).isPresent();
    }

    private void awaitProductStock(String productId, int stock, ProductStatus status) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            var found = productRepository.findById(productId);
            if (found.isPresent()
                    && found.get().getStockQuantity() == stock
                    && found.get().getStatus() == status) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(productRepository.findById(productId))
                .isPresent()
                .get()
                .satisfies(view -> {
                    assertThat(view.getStockQuantity()).isEqualTo(stock);
                    assertThat(view.getStatus()).isEqualTo(status);
                });
    }
}
