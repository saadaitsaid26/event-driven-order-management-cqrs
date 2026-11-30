package com.enset.ordermanagement.customer.api;

import com.enset.ordermanagement.customer.query.GetCustomerByIdQuery;
import com.enset.ordermanagement.customer.query.ListCustomersQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Query-side REST controller dispatching queries to the MySQL projection via Axon QueryGateway.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerQueryController {

    private final QueryGateway queryGateway;

    public CustomerQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public List<CustomerResponse> list(@RequestParam(required = false) Boolean active,
                                       @RequestParam(required = false) String search) {
        return queryGateway.query(
                new ListCustomersQuery(active, search),
                ResponseTypes.instanceOf(CustomerListResponse.class)).join().items();
    }

    @GetMapping("/{customerId}")
    public CustomerResponse get(@PathVariable String customerId) {
        return queryGateway.query(
                new GetCustomerByIdQuery(customerId),
                ResponseTypes.instanceOf(CustomerResponse.class)).join();
    }
}
