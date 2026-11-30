package com.enset.ordermanagement.analytics.query;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * MySQL read model storing five-second tumbling window order aggregations.
 */
@Entity
@Table(name = "order_window_view")
public class OrderWindowView {

    @Id
    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "order_count", nullable = false)
    private long orderCount;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OrderWindowView() {
    }

    public OrderWindowView(Instant windowStart, Instant windowEnd, long orderCount,
                           BigDecimal totalAmount, String currency, Instant updatedAt) {
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.orderCount = orderCount;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.updatedAt = updatedAt;
    }

    public void updateFromStream(long orderCount, BigDecimal totalAmount, String currency, Instant updatedAt) {
        this.orderCount = orderCount;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.updatedAt = updatedAt;
    }

    public Instant getWindowStart() {
        return windowStart;
    }

    public Instant getWindowEnd() {
        return windowEnd;
    }

    public long getOrderCount() {
        return orderCount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
