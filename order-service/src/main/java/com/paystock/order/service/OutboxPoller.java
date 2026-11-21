package com.paystock.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paystock.order.client.PaymentClient;
import com.paystock.order.dto.NotificationRequest;
import com.paystock.order.model.OutboxEvent;
import com.paystock.order.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);

    private final OutboxEventRepository outboxEventRepository;
    private final PaymentClient paymentClient;
    private final ObjectMapper objectMapper;

    @Value("${outbox.batch-size:50}")
    private int batchSize;

    public OutboxPoller(OutboxEventRepository outboxEventRepository,
                        PaymentClient paymentClient,
                        ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.paymentClient = paymentClient;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedRateString = "${outbox.poll-interval-ms:5000}")
    @Transactional
    public void poll() {
        // FOR UPDATE SKIP LOCKED in the query prevents concurrent pollers from picking the same events.
        List<OutboxEvent> events = outboxEventRepository.findUnprocessedForUpdate(batchSize);
        if (events.isEmpty()) {
            return;
        }
        log.debug("Processing {} outbox events", events.size());
        for (OutboxEvent event : events) {
            processEvent(event);
        }
    }

    private void processEvent(OutboxEvent event) {
        try {
            NotificationRequest notification = objectMapper.readValue(event.getPayload(), NotificationRequest.class);
            boolean success = paymentClient.sendNotification(notification);
            if (success) {
                outboxEventRepository.markProcessed(event.getId(), LocalDateTime.now());
                log.debug("Outbox event {} processed", event.getId());
            } else {
                log.warn("Outbox event {} not sent, will retry on next poll", event.getId());
            }
        } catch (Exception e) {
            log.warn("Failed to process outbox event {}: {}", event.getId(), e.getMessage());
        }
    }
}
