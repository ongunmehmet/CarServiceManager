package org.example.carservicemanager.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.carservicemanager.dto.EventMessage;
import org.example.carservicemanager.entity.OutboxEvent;
import org.example.carservicemanager.messaging.RabbitEventPublisher;
import org.example.carservicemanager.repository.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxProcessor {

    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);
    private static final int MAX_ATTEMPTS = 5;

    private final OutboxRepository outboxRepository;
    private final RabbitEventPublisher publisher;
    private final ObjectMapper objectMapper;

    public OutboxProcessor(OutboxRepository outboxRepository,
                           RabbitEventPublisher publisher,
                           ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void process(Long outboxId) {
        OutboxEvent event = outboxRepository.findById(outboxId).orElse(null);
        if (event == null || event.getStatus() != OutboxEvent.Status.PENDING) {
            return;
        }
        try {
            publisher.publish(toEnvelope(event));
            event.markPublished();
        } catch (Exception e) {
            event.markFailed(e.getMessage());
            if (event.getAttempts() >= MAX_ATTEMPTS) {
                event.markDead();
                log.error("Outbox event {} ({}) parked as FAILED after {} attempts: {}",
                        event.getEventId(), event.getEventType(), event.getAttempts(), e.getMessage());
            } else {
                log.warn("Outbox event {} publish failed (attempt {}), will retry: {}",
                        event.getEventId(), event.getAttempts(), e.getMessage());
            }
        }
        outboxRepository.save(event);
    }

    private EventMessage toEnvelope(OutboxEvent event) {
        JsonNode payload;
        try {
            payload = objectMapper.readTree(event.getPayload());
        } catch (Exception e) {
            throw new IllegalStateException("Corrupt outbox payload for event " + event.getEventId(), e);
        }
        return new EventMessage(
                event.getEventId(),
                event.getAggregateType(),
                event.getAggregateId(),
                event.getEventType(),
                event.getCreatedAt(),
                payload);
    }
}