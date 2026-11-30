package com.enset.ordermanagement.customer.query;

import com.enset.ordermanagement.customer.api.CustomerListResponse;
import com.enset.ordermanagement.customer.api.CustomerNotFoundException;
import com.enset.ordermanagement.customer.api.CustomerResponse;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Query-side handler serving customer read requests exclusively from the MySQL projection.
 */
@Component
@Transactional(readOnly = true)
public class CustomerQueryHandler {

    private final CustomerRepository repository;

    public CustomerQueryHandler(CustomerRepository repository) {
        this.repository = repository;
    }

    @QueryHandler
    public CustomerListResponse handle(ListCustomersQuery query) {
        String normalizedSearch = query.search() == null || query.search().isBlank()
                ? null
                : query.search().trim();
        return new CustomerListResponse(repository.search(query.active(), normalizedSearch).stream()
                .map(CustomerResponse::from)
                .toList());
    }

    @QueryHandler
    public CustomerResponse handle(GetCustomerByIdQuery query) {
        return repository.findById(query.customerId())
                .map(CustomerResponse::from)
                .orElseThrow(() -> new CustomerNotFoundException(query.customerId()));
    }
}
