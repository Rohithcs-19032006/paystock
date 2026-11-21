package com.paystock.order.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    private String reason;

    public OrderStatusHistory() {}

    public OrderStatusHistory(Order order, OrderStatus status, String reason) {
        this.order = order;
        this.status = status;
        this.reason = reason;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public OrderStatus getStatus() { return status; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public String getReason() { return reason; }

    public void setId(Long id) { this.id = id; }
    public void setOrder(Order order) { this.order = order; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
    public void setReason(String reason) { this.reason = reason; }
}
