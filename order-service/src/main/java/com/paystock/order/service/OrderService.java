package com.paystock.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paystock.order.dto.CreateOrderRequest;
import com.paystock.order.dto.ItemResponse;
import com.paystock.order.dto.NotificationRequest;
import com.paystock.order.dto.OrderItemRequest;
import com.paystock.order.dto.OrderResponse;
import com.paystock.order.dto.PageResponse;
import com.paystock.order.dto.PaymentRequest;
import com.paystock.order.dto.RefundRequest;
import com.paystock.order.dto.StatusHistoryResponse;
import com.paystock.order.exception.ApplicationException;
import com.paystock.order.exception.InvalidOrderStateException;
import com.paystock.order.exception.InventoryUnavailableException;
import com.paystock.order.exception.OrderNotFoundException;
import com.paystock.order.client.PaymentClient;
import com.paystock.order.model.Order;
import com.paystock.order.model.OrderItem;
import com.paystock.order.model.OrderStatus;
import com.paystock.order.model.OrderStatusHistory;
import com.paystock.order.model.OutboxEvent;
import com.paystock.order.model.Product;
import com.paystock.order.repository.OrderRepository;
import com.paystock.order.repository.OutboxEventRepository;
import com.paystock.order.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final ExecutorService sagaExecutor;
    private final SagaService sagaService;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        OutboxEventRepository outboxEventRepository,
                        ObjectMapper objectMapper,
                        @Qualifier("sagaExecutor") ExecutorService sagaExecutor,
                        @Lazy SagaService sagaService,
                        PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.sagaExecutor = sagaExecutor;
        this.sagaService = sagaService;
        this.paymentClient = paymentClient;
    }

    @Transactional
    public Long createOrder(CreateOrderRequest request) {
        List<OrderItem> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ApplicationException("PRODUCT_NOT_FOUND", "Product not found: " + itemRequest.productId()));
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(itemRequest.quantity()));
            totalAmount = totalAmount.add(lineTotal);
            items.add(new OrderItem(null, product.getId(), product.getName(), product.getPrice(), itemRequest.quantity()));
        }

        Order order = new Order(request.customerId(), OrderStatus.PENDING, totalAmount);
        for (OrderItem item : items) {
            item.setOrder(order);
            order.getItems().add(item);
        }
        order.getStatusHistory().add(new OrderStatusHistory(order, OrderStatus.PENDING, "Order created"));

        Order saved = orderRepository.save(order);
        log.info("Created order {} for customer {} total {}", saved.getId(), request.customerId(), totalAmount);

        submitSaga(saved.getId());
        return saved.getId();
    }

    void submitSaga(Long orderId) {
        String correlationId = MDC.get("correlationId");
        // Submit only after the outer @Transactional commits so the order row is visible to the saga.
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchSaga(orderId, correlationId);
                }
            });
        } else {
            dispatchSaga(orderId, correlationId);
        }
    }

    private void dispatchSaga(Long orderId, String correlationId) {
        sagaExecutor.submit(() -> {
            MDC.put("correlationId", correlationId != null ? correlationId : "");
            try {
                sagaService.executeSaga(orderId);
            } catch (Exception e) {
                log.error("Saga failed for order {}", orderId, e);
            } finally {
                MDC.clear();
            }
        });
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id, String customerId, boolean isAdmin) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
        if (!isAdmin && !order.getCustomerId().equals(customerId)) {
            throw new ApplicationException("ACCESS_DENIED", "You can only view your own orders");
        }
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listOrders(int page, int size, OrderStatus status,
                                                    String customerId, boolean isAdmin) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Order> orders;
        if (isAdmin) {
            orders = (status != null)
                    ? orderRepository.findByStatus(status, pageable)
                    : orderRepository.findAll(pageable);
        } else {
            orders = (status != null)
                    ? orderRepository.findByCustomerIdAndStatus(customerId, status, pageable)
                    : orderRepository.findByCustomerId(customerId, pageable);
        }
        List<OrderResponse> content = orders.map(this::toResponse).getContent();
        return new PageResponse<>(content, page, size, orders.getTotalElements(), orders.getTotalPages());
    }

    @Transactional
    public void cancelOrder(Long id, String customerId, boolean isAdmin) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
        if (!isAdmin && !order.getCustomerId().equals(customerId)) {
            throw new ApplicationException("ACCESS_DENIED", "You can only cancel your own orders");
        }
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new InvalidOrderStateException("Only CONFIRMED orders can be cancelled, current: " + order.getStatus());
        }

        log.info("Cancelling order {}", id);
        RefundRequest refundRequest = new RefundRequest(id, "refund-" + id);
        paymentClient.refund(refundRequest);
        releaseStock(id);
        updateStatus(id, OrderStatus.CANCELLED, "Order cancelled by user");
    }

    @Transactional
    public void updateStatus(Long orderId, OrderStatus newStatus, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        order.setStatus(newStatus);
        order.getStatusHistory().add(new OrderStatusHistory(order, newStatus, reason));
        orderRepository.save(order);
        writeOutbox(order, newStatus);
        log.info("Order {} status changed to {}", orderId, newStatus);
    }

    private void writeOutbox(Order order, OrderStatus newStatus) {
        NotificationRequest notification = new NotificationRequest(
                order.getId(),
                order.getCustomerId(),
                "ORDER_STATUS_CHANGED",
                newStatus.name(),
                order.getTotalAmount(),
                LocalDateTime.now()
        );
        try {
            String payload = objectMapper.writeValueAsString(notification);
            outboxEventRepository.save(new OutboxEvent(order.getId(), "ORDER_STATUS_CHANGED", payload));
        } catch (JsonProcessingException e) {
            throw new ApplicationException("SERIALIZATION_ERROR", "Failed to serialize notification", e);
        }
    }

    @Transactional
    public boolean reserveStock(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        for (OrderItem item : order.getItems()) {
            int updated = productRepository.reserveStock(item.getProductId(), item.getQuantity());
            if (updated == 0) {
                throw new InventoryUnavailableException(
                        "Insufficient stock for product " + item.getProductId());
            }
        }
        return true;
    }

    @Transactional
    public void releaseStock(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        for (OrderItem item : order.getItems()) {
            productRepository.releaseStock(item.getProductId(), item.getQuantity());
        }
        log.info("Released stock for order {}", orderId);
    }

    @Transactional
    public void reserveStockAndMark(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        for (OrderItem item : order.getItems()) {
            int updated = productRepository.reserveStock(item.getProductId(), item.getQuantity());
            if (updated == 0) {
                throw new InventoryUnavailableException(
                        "Insufficient stock for product " + item.getProductId());
            }
        }
        order.setStatus(OrderStatus.STOCK_RESERVED);
        order.getStatusHistory().add(new OrderStatusHistory(order, OrderStatus.STOCK_RESERVED, "Stock reserved"));
        orderRepository.save(order);
        writeOutbox(order, OrderStatus.STOCK_RESERVED);
        log.info("Order {} stock reserved", orderId);
    }

    @Transactional
    public void releaseStockAndMark(Long orderId, OrderStatus newStatus, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        for (OrderItem item : order.getItems()) {
            productRepository.releaseStock(item.getProductId(), item.getQuantity());
        }
        order.setStatus(newStatus);
        order.getStatusHistory().add(new OrderStatusHistory(order, newStatus, reason));
        orderRepository.save(order);
        writeOutbox(order, newStatus);
        log.info("Order {} stock released, marked {}", orderId, newStatus);
    }

    @Transactional(readOnly = true)
    public Optional<Order> findOrder(Long orderId) {
        return orderRepository.findById(orderId);
    }

    PaymentRequest buildPaymentRequest(Order order) {
        return new PaymentRequest(order.getId(), order.getCustomerId(), order.getTotalAmount(), "order-" + order.getId());
    }

    private OrderResponse toResponse(Order order) {
        List<ItemResponse> items = order.getItems().stream()
                .map(i -> new ItemResponse(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity()))
                .toList();
        List<StatusHistoryResponse> history = order.getStatusHistory().stream()
                .map(h -> new StatusHistoryResponse(h.getStatus().name(), h.getChangedAt(), h.getReason()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus().name(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                items,
                history
        );
    }
}
