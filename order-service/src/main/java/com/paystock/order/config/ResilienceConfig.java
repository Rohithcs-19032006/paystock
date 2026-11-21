package com.paystock.order.config;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.Duration;

@Configuration
public class ResilienceConfig {

    @Bean
    public Retry paymentRetry(
            @Value("${resilience.payment.retry.max-attempts:3}") int maxAttempts,
            @Value("${resilience.payment.retry.initial-interval:1s}") Duration initialInterval,
            @Value("${resilience.payment.retry.multiplier:2.0}") double multiplier) {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(maxAttempts)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(initialInterval.toMillis(), multiplier))
                .retryOnException(e -> isRetryable(e))
                .build();
        return Retry.of("paymentRetry", config);
    }

    @Bean
    public CircuitBreaker paymentCircuitBreaker(
            @Value("${resilience.payment.circuit.failure-rate-threshold:50}") float failureRateThreshold,
            @Value("${resilience.payment.circuit.wait-duration:30s}") Duration waitDuration,
            @Value("${resilience.payment.circuit.sliding-window-size:10}") int slidingWindowSize,
            @Value("${resilience.payment.circuit.minimum-calls:5}") int minimumCalls,
            @Value("${resilience.payment.circuit.permitted-half-open-calls:3}") int permittedHalfOpenCalls) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(failureRateThreshold)
                .waitDurationInOpenState(waitDuration)
                .slidingWindowSize(slidingWindowSize)
                .minimumNumberOfCalls(minimumCalls)
                .permittedNumberOfCallsInHalfOpenState(permittedHalfOpenCalls)
                .build();
        return CircuitBreaker.of("paymentCircuitBreaker", config);
    }

    private boolean isRetryable(Throwable e) {
        if (e instanceof CallNotPermittedException) return false;
        return e instanceof ResourceAccessException || e instanceof HttpServerErrorException;
    }
}
