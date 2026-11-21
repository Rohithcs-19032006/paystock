package com.paystock.order.service;

import com.paystock.order.client.PaymentClient;
import com.paystock.order.dto.PaymentRequest;
import com.paystock.order.dto.PaymentResponse;
import com.paystock.order.exception.InventoryUnavailableException;
import com.paystock.order.exception.PaymentFailedException;
import com.paystock.order.model.Order;
import com.paystock.order.model.OrderItem;
import com.paystock.order.model.OrderStatus;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SagaServiceTest {

    @Mock
    private OrderService orderService;

    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private SagaService sagaService;

    private Order testOrder;

    @BeforeEach
    void setUp() {
        testOrder = new Order("customer-1", OrderStatus.PENDING, new BigDecimal("99.99"));
        testOrder.setId(1L);
        OrderItem item = new OrderItem(testOrder, 1L, "Widget", new BigDecimal("99.99"), 1);
        testOrder.getItems().add(item);
    }

    @Test
    void successPath_reservesStockChargesPaymentConfirms() {
        when(orderService.findOrder(1L)).thenReturn(Optional.of(testOrder));
        when(orderService.buildPaymentRequest(testOrder))
                .thenReturn(new PaymentRequest(1L, "customer-1", new BigDecimal("99.99"), "order-1"));
        when(paymentClient.charge(any())).thenReturn(new PaymentResponse("txn-123", "COMPLETED"));

        sagaService.executeSaga(1L);

        verify(orderService).reserveStockAndMark(1L);
        verify(paymentClient).charge(any());
        verify(orderService).updateStatus(eq(1L), eq(OrderStatus.CONFIRMED), anyString());
        verify(orderService, never()).releaseStockAndMark(anyLong(), any(), anyString());
    }

    @Test
    void paymentFailure_releasesStockMarksPaymentFailed() {
        when(orderService.findOrder(1L)).thenReturn(Optional.of(testOrder));
        when(orderService.buildPaymentRequest(testOrder))
                .thenReturn(new PaymentRequest(1L, "customer-1", new BigDecimal("99.99"), "order-1"));
        when(paymentClient.charge(any())).thenThrow(new PaymentFailedException("Gateway declined"));

        sagaService.executeSaga(1L);

        verify(orderService).reserveStockAndMark(1L);
        verify(orderService).releaseStockAndMark(eq(1L), eq(OrderStatus.PAYMENT_FAILED), anyString());
        verify(orderService, never()).updateStatus(anyLong(), eq(OrderStatus.CONFIRMED), anyString());
    }

    @Test
    void stockUnavailable_marksRejectedNoPayment() {
        when(orderService.findOrder(1L)).thenReturn(Optional.of(testOrder));
        doThrow(new InventoryUnavailableException("Insufficient stock for product 1"))
                .when(orderService).reserveStockAndMark(1L);

        sagaService.executeSaga(1L);

        verify(orderService).updateStatus(eq(1L), eq(OrderStatus.REJECTED), anyString());
        verify(paymentClient, never()).charge(any());
        verify(orderService, never()).releaseStockAndMark(anyLong(), any(), anyString());
    }

    @Test
    void circuitOpen_releasesStockMarksPaymentFailed() {
        when(orderService.findOrder(1L)).thenReturn(Optional.of(testOrder));
        when(orderService.buildPaymentRequest(testOrder))
                .thenReturn(new PaymentRequest(1L, "customer-1", new BigDecimal("99.99"), "order-1"));

        CircuitBreaker openCb = CircuitBreaker.of("test",
                CircuitBreakerConfig.custom().slidingWindowSize(1).build());
        openCb.transitionToOpenState();
        when(paymentClient.charge(any()))
                .thenThrow(CallNotPermittedException.createCallNotPermittedException(openCb));

        sagaService.executeSaga(1L);

        verify(orderService).reserveStockAndMark(1L);
        verify(orderService).releaseStockAndMark(eq(1L), eq(OrderStatus.PAYMENT_FAILED), anyString());
    }

    @Test
    void orderNotFound_sagaSkips() {
        when(orderService.findOrder(99L)).thenReturn(Optional.empty());

        sagaService.executeSaga(99L);

        verify(orderService, never()).reserveStockAndMark(anyLong());
        verify(paymentClient, never()).charge(any());
    }

    @Test
    void orderAlreadyProcessed_sagaSkips() {
        testOrder.setStatus(OrderStatus.CONFIRMED);
        when(orderService.findOrder(1L)).thenReturn(Optional.of(testOrder));

        sagaService.executeSaga(1L);

        verify(orderService, never()).reserveStockAndMark(anyLong());
    }
}
