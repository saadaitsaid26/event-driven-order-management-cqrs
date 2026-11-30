package com.enset.ordermanagement.analytics.api;

import com.enset.ordermanagement.analytics.configuration.SecurityConfig;
import com.enset.ordermanagement.analytics.query.OrderWindowRepository;
import com.enset.ordermanagement.analytics.query.OrderWindowView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnalyticsQueryController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "USER")
class AnalyticsQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderWindowRepository repository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsWindowsAndLatestMetrics() throws Exception {
        Instant start = Instant.parse("2026-03-01T10:00:00Z");
        OrderWindowView view = new OrderWindowView(start, start.plusSeconds(5), 3L,
                new BigDecimal("450.25"), "EUR", start.plusSeconds(5));

        when(repository.findAllByOrderByWindowStartDesc(any())).thenReturn(List.of(view));
        when(repository.findFirstByOrderByWindowStartDesc()).thenReturn(Optional.of(view));

        mockMvc.perform(get("/api/analytics/orders/windows"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderCount").value(3))
                .andExpect(jsonPath("$[0].totalAmount").value(450.25))
                .andExpect(jsonPath("$[0].currency").value("EUR"));

        mockMvc.perform(get("/api/analytics/orders/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCount").value(3))
                .andExpect(jsonPath("$.totalAmount").value(450.25));
    }

    @Test
    void returnsZeroFallbackWhenNoWindowsExistYet() throws Exception {
        when(repository.findFirstByOrderByWindowStartDesc()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/analytics/orders/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCount").value(0))
                .andExpect(jsonPath("$.totalAmount").value(0.00))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    @WithAnonymousUser
    void rejectsUnauthenticatedAnalyticsAccess() throws Exception {
        mockMvc.perform(get("/api/analytics/orders/latest"))
                .andExpect(status().isUnauthorized());
    }
}
