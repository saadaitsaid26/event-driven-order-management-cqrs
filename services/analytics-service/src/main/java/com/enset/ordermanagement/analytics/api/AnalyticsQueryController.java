package com.enset.ordermanagement.analytics.api;

import com.enset.ordermanagement.analytics.query.OrderWindowRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics/orders")
public class AnalyticsQueryController {

    private final OrderWindowRepository repository;

    public AnalyticsQueryController(OrderWindowRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/windows")
    public List<OrderWindowResponse> windows(@RequestParam(defaultValue = "20") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return repository.findAllByOrderByWindowStartDesc(PageRequest.of(0, safeLimit)).stream()
                .map(OrderWindowResponse::from)
                .toList();
    }

    @GetMapping("/latest")
    public OrderWindowResponse latest() {
        return repository.findFirstByOrderByWindowStartDesc()
                .map(OrderWindowResponse::from)
                .orElseGet(OrderWindowResponse::empty);
    }
}
