package com.paystock.order.service;

import com.paystock.order.client.PaymentClient;
import com.paystock.order.dto.PaymentRequest;
import com.paystock.order.dto.PaymentResponse;
import com.paystock.order.exception.InventoryUnavailableException;
import com.paystock.order.exception.PaymentFailedException;
import com.paystock.order.model.Order;
import com.paystock.order.model.OrderStatus;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SagaService {

    private static final Logger log = LoggerFactory.getLogger(SagaService.class);

    private final OrderService orderService;
    private final PaymentClient paymentClient;

    public SagaService(OrderService orderService, PaymentClient paymentClient) {
        this.orderService = orderService;
        this.paymentClient = paymentClient;
    }

    public void executeSaga(Long orderId) {
        Optional<Order> opt = orderService.findOrder(orderId);
        if (opt.isEmpty()) {
            log.warn("Order {} not found, saga skipped", orderId);
            return;
        }
        Order order = opt.get();
        if (order.getStatus() != OrderStatus.PENDING) {
            log.info("Order {} already processed: {}, saga skipped", orderId, order.getStatus());
            return;
        }

        log.info("Starting saga for order {}", orderId);
        try {
            orderService.reserveStockAndMark(orderId);

            PaymentRequest paymentRequest = orderService.buildPaymentRequest(order);
            PaymentResponse response = paymentClient.charge(paymentRequest);

            orderService.updateStatus(orderId, OrderStatus.CONFIRMED,
                    "Payment confirmed: " + response.paymentId());
            log.info("Saga completed for order {}", orderId);

        } catch (InventoryUnavailableException e) {
            log.warn("Stock unavailable for order {}: {}", orderId, e.getMessage());
            orderService.updateStatus(orderId, OrderStatus.REJECTED, e.getMessage());

        } catch (PaymentFailedException e) {
            log.warn("Payment failed for order {}: {}", orderId, e.getMessage());
            orderService.releaseStockAndMark(orderId, OrderStatus.PAYMENT_FAILED, e.getMessage());

        } catch (CallNotPermittedException e) {
            log.error("Circuit breaker open for order {}: {}", orderId, e.getMessage());
            orderService.releaseStockAndMark(orderId, OrderStatus.PAYMENT_FAILED,
                    "Payment service unavailable (circuit open)");

        } catch (Exception e) {
            log.error("Unexpected error in saga for order {}", orderId, e);
            orderService.releaseStockAndMark(orderId, OrderStatus.PAYMENT_FAILED,
                    "Payment error: " + e.getMessage());
        }
    }
}
