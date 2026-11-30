package com.enset.ordermanagement.customer.api;

import com.enset.ordermanagement.customer.query.CustomerRepository;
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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:customer_it;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "axon.axonserver.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class CustomerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomerRepository repository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void executesFullCqrsAndEventSourcingLifecycle() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nadia Benali",
                                  "address": "45 Boulevard d'Anfa, Casablanca",
                                  "email": "nadia@example.com",
                                  "phone": "+212611223344"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode body = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String customerId = body.get("customerId").asText();

        awaitProjection(customerId, true);

        mockMvc.perform(get("/api/customers/{id}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nadia Benali"))
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(put("/api/customers/{id}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nadia Benali-Amrani",
                                  "address": "10 Avenue Hassan II, Mohammedia",
                                  "email": "nadia.amrani@example.com",
                                  "phone": "+212611223355"
                                }
                                """))
                .andExpect(status().isAccepted());

        awaitUpdatedName(customerId, "Nadia Benali-Amrani");

        mockMvc.perform(delete("/api/customers/{id}", customerId))
                .andExpect(status().isAccepted());

        awaitProjection(customerId, false);

        mockMvc.perform(get("/api/customers/{id}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.name").value("Nadia Benali-Amrani"));
    }

    private void awaitProjection(String customerId, boolean expectedActive) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            var found = repository.findById(customerId);
            if (found.isPresent() && found.get().isActive() == expectedActive) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(repository.findById(customerId))
                .isPresent()
                .get()
                .satisfies(view -> assertThat(view.isActive()).isEqualTo(expectedActive));
    }

    private void awaitUpdatedName(String customerId, String expectedName) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            var found = repository.findById(customerId);
            if (found.isPresent() && expectedName.equals(found.get().getName())) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(repository.findById(customerId))
                .isPresent()
                .get()
                .satisfies(view -> assertThat(view.getName()).isEqualTo(expectedName));
    }
}
