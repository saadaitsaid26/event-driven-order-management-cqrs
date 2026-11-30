package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.domain.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "order_summary_view")
public class OrderSummaryView {

    @Id
    @Column(name = "order_id", length = 36, nullable = false)
    private String orderId;

    @Column(name = "customer_id", length = 36, nullable = false)
    private String customerId;

    @Column(name = "customer_name", length = 150, nullable = false)
    private String customerName;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @Column(name = "delivery_address", length = 255, nullable = false)
    private String deliveryAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "line_count", nullable = false)
    private int lineCount;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OrderSummaryView() {
    }

    public OrderSummaryView(String orderId, String customerId, String customerName,
                            LocalDate orderDate, LocalDate deliveryDate, String deliveryAddress,
                            OrderStatus status, BigDecimal totalAmount, String currency,
                            int lineCount, Instant updatedAt) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.orderDate = orderDate;
        this.deliveryDate = deliveryDate;
        this.deliveryAddress = deliveryAddress;
        this.status = status;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.lineCount = lineCount;
        this.updatedAt = updatedAt;
    }

    public void applyTotals(BigDecimal totalAmount, int lineCount, Instant occurredAt) {
        this.totalAmount = totalAmount;
        this.lineCount = lineCount;
        this.updatedAt = occurredAt;
    }

    public void applyStatus(OrderStatus status, Instant occurredAt) {
        this.status = status;
        this.updatedAt = occurredAt;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public int getLineCount() {
        return lineCount;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
