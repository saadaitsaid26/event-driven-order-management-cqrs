package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.configuration.SecurityConfig;
import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.query.GetCategoryByIdQuery;
import com.enset.ordermanagement.inventory.query.GetProductByIdQuery;
import com.enset.ordermanagement.inventory.query.ListCategoriesQuery;
import com.enset.ordermanagement.inventory.query.ListProductsQuery;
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
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        CategoryCommandController.class,
        CategoryQueryController.class,
        ProductCommandController.class,
        ProductQueryController.class
})
@Import({ApiExceptionHandler.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class InventoryControllerTest {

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
    void listsCategoriesAndProducts() throws Exception {
        when(queryGateway.query(any(ListCategoriesQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(new CategoryListResponse(List.of(categoryResponse()))));
        when(queryGateway.query(any(ListProductsQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(new ProductListResponse(List.of(productResponse()))));

        mockMvc.perform(get("/api/inventory/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Electronics"));

        mockMvc.perform(get("/api/inventory/products").param("categoryId", "cat-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Laptop Pro"))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void createsProductWhenCategoryExists() throws Exception {
        when(queryGateway.query(any(GetCategoryByIdQuery.class), any(ResponseType.class)))
                .thenReturn(CompletableFuture.completedFuture(categoryResponse()));

        mockMvc.perform(post("/api/inventory/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "cat-1",
                                  "name": "Laptop Pro",
                                  "price": 1299.90,
                                  "stockQuantity": 10,
                                  "status": "AVAILABLE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"));

        verify(commandGateway).sendAndWait(any());
    }

    @Test
    void rejectsInvalidProductPrice() throws Exception {
        mockMvc.perform(post("/api/inventory/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "cat-1",
                                  "name": "Laptop Pro",
                                  "price": 0,
                                  "stockQuantity": 10
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adjustsStockAndChangesStatus() throws Exception {
        mockMvc.perform(patch("/api/inventory/products/prod-1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"delta": 5, "reason": "Restock"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("STOCK_ADJUSTED"));

        mockMvc.perform(patch("/api/inventory/products/prod-1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PRODUCTION"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("STATUS_CHANGED"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsNotFoundForMissingProduct() throws Exception {
        CompletableFuture<Object> failed = new CompletableFuture<>();
        failed.completeExceptionally(new ProductNotFoundException("missing"));
        when(queryGateway.query(any(GetProductByIdQuery.class), any(ResponseType.class)))
                .thenReturn(failed);

        mockMvc.perform(get("/api/inventory/products/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithAnonymousUser
    void rejectsUnauthenticatedInventoryAccess() throws Exception {
        mockMvc.perform(get("/api/inventory/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ORDER_MANAGER")
    void forbidsInventoryMutationForOrderManager() throws Exception {
        mockMvc.perform(patch("/api/inventory/products/prod-1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PRODUCTION"}
                                """))
                .andExpect(status().isForbidden());
    }

    private CategoryResponse categoryResponse() {
        Instant t = Instant.parse("2026-02-01T09:00:00Z");
        return new CategoryResponse("cat-1", "Electronics", "Computers", t, t);
    }

    private ProductResponse productResponse() {
        Instant t = Instant.parse("2026-02-01T09:00:00Z");
        return new ProductResponse("prod-1", "cat-1", "Electronics", "Laptop Pro",
                new BigDecimal("1299.90"), 10, ProductStatus.AVAILABLE, t, t);
    }
}
