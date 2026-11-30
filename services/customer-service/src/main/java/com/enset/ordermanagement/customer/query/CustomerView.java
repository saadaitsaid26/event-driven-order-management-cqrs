package com.enset.ordermanagement.customer.query;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * MySQL read model. It is deliberately independent from the event-sourced
 * aggregate and is only written by the projection.
 */
@Entity
@Table(name = "customer_view")
public class CustomerView {

    @Id
    @Column(name = "customer_id", length = 36, nullable = false)
    private String customerId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 190)
    private String email;

    @Column(nullable = false, length = 40)
    private String phone;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerView() {
        // Required by JPA.
    }

    public CustomerView(String customerId, String name, String address, String email,
                        String phone, boolean active, Instant createdAt, Instant updatedAt) {
        this.customerId = customerId;
        this.name = name;
        this.address = address;
        this.email = email;
        this.phone = phone;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void applyCreated(String name, String address, String email, String phone, Instant occurredAt) {
        this.name = name;
        this.address = address;
        this.email = email;
        this.phone = phone;
        this.active = true;
        this.createdAt = occurredAt;
        this.updatedAt = occurredAt;
    }

    public void applyUpdated(String name, String address, String email, String phone, Instant occurredAt) {
        this.name = name;
        this.address = address;
        this.email = email;
        this.phone = phone;
        this.updatedAt = occurredAt;
    }

    public void applyDeactivated(Instant occurredAt) {
        this.active = false;
        this.updatedAt = occurredAt;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
