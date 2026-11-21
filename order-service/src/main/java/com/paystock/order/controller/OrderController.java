package com.paystock.order.controller;

import com.paystock.order.config.SecurityUtils;
import com.paystock.order.dto.CreateOrderRequest;
import com.paystock.order.dto.OrderResponse;
import com.paystock.order.dto.PageResponse;
import com.paystock.order.model.OrderStatus;
import com.paystock.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Long>> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Long orderId = orderService.createOrder(request);
        return ResponseEntity.accepted().body(Map.of("orderId", orderId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable Long id) {
        String customerId = SecurityUtils.getCurrentCustomerId();
        boolean isAdmin = SecurityUtils.isAdmin();
        return ResponseEntity.ok(orderService.getOrder(id, customerId, isAdmin));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderResponse>> listOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status) {
        String customerId = SecurityUtils.getCurrentCustomerId();
        boolean isAdmin = SecurityUtils.isAdmin();
        return ResponseEntity.ok(orderService.listOrders(page, size, status, customerId, isAdmin));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelOrder(@PathVariable Long id) {
        String customerId = SecurityUtils.getCurrentCustomerId();
        boolean isAdmin = SecurityUtils.isAdmin();
        orderService.cancelOrder(id, customerId, isAdmin);
        return ResponseEntity.noContent().build();
    }
}
