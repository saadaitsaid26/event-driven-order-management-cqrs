package com.enset.ordermanagement.customer.api;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(String customerId) {
        super("Customer " + customerId + " was not found");
    }
}
