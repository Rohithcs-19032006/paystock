package com.paystock.order.client;

import com.paystock.order.config.InternalJwtTokenProvider;
import com.paystock.order.dto.NotificationRequest;
import com.paystock.order.dto.PaymentRequest;
import com.paystock.order.dto.PaymentResponse;
import com.paystock.order.dto.RefundRequest;
import com.paystock.order.exception.PaymentFailedException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);
    private static final String SUCCESS_STATUS = "COMPLETED";

    private final RestClient restClient;
    private final Retry retry;
    private final CircuitBreaker circuitBreaker;
    private final InternalJwtTokenProvider tokenProvider;

    public PaymentClient(RestClient paymentRestClient,
                         Retry paymentRetry,
                         CircuitBreaker paymentCircuitBreaker,
                         InternalJwtTokenProvider tokenProvider) {
        this.restClient = paymentRestClient;
        this.retry = paymentRetry;
        this.circuitBreaker = paymentCircuitBreaker;
        this.tokenProvider = tokenProvider;
    }

    public PaymentResponse charge(PaymentRequest request) {
        // The idempotency key is stable across retries (order-{id}), so safe to retry with same key.
        var supplier = CircuitBreaker.decorateSupplier(circuitBreaker, () -> doCharge(request));
        var withRetry = Retry.decorateSupplier(retry, supplier);
        PaymentResponse response = withRetry.get();
        if (!SUCCESS_STATUS.equalsIgnoreCase(response.status())) {
            throw new PaymentFailedException("Payment failed with status: " + response.status());
        }
        log.debug("Payment completed for order {}", request.orderId());
        return response;
    }

    public void refund(RefundRequest request) {
        var supplier = CircuitBreaker.decorateSupplier(circuitBreaker, () -> doRefund(request));
        var withRetry = Retry.decorateSupplier(retry, supplier);
        withRetry.get();
        log.debug("Refund completed for order {}", request.orderId());
    }

    public boolean sendNotification(NotificationRequest notification) {
        try {
            restClient.post()
                    .uri("/api/notifications")
                    .header("X-Correlation-Id", currentCorrelationId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(notification)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Notification sent for order {} event {}", notification.orderId(), notification.eventType());
            return true;
        } catch (Exception e) {
            log.warn("Failed to send notification for order {}: {}", notification.orderId(), e.getMessage());
            return false;
        }
    }

    private PaymentResponse doCharge(PaymentRequest request) {
        return restClient.post()
                .uri("/api/payments")
                .header("Authorization", "Bearer " + tokenProvider.generateServiceToken())
                .header("X-Correlation-Id", currentCorrelationId())
                .header("Idempotency-Key", request.idempotencyKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PaymentResponse.class);
    }

    private Void doRefund(RefundRequest request) {
        restClient.post()
                .uri("/api/payments/{orderId}/refund", request.orderId())
                .header("Authorization", "Bearer " + tokenProvider.generateServiceToken())
                .header("X-Correlation-Id", currentCorrelationId())
                .header("Idempotency-Key", request.idempotencyKey())
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .toBodilessEntity();
        return null;
    }

    private String currentCorrelationId() {
        String id = MDC.get("correlationId");
        return id != null ? id : "";
    }
}
