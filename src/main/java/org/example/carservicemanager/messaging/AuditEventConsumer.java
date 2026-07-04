package org.example.carservicemanager.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.carservicemanager.dto.EventMessage;
import org.example.carservicemanager.entity.AuditLog;
import org.example.carservicemanager.entity.ProcessedEvent;
import org.example.carservicemanager.repository.AuditLogRepository;
import org.example.carservicemanager.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes domain events and persists them to the audit_log, plus a standardized
 * application log line. Delivery is at-least-once, so processing is idempotent: the
 * event_id is recorded in processed_events (PK) and audit_log has a unique event_id —
 * a redelivered event is detected and skipped rather than double-written.
 */
@Component
public class AuditEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditEventConsumer.class);

    private final AuditLogRepository auditLogRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public AuditEventConsumer(AuditLogRepository auditLogRepository,
                              ProcessedEventRepository processedEventRepository,
                              ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "${audit.queue}")
    @Transactional
    public void onEvent(EventMessage envelope) {
        if (envelope == null || envelope.eventId() == null) {
            log.warn("Dropping audit message with no event id");
            return;
        }
        if (processedEventRepository.existsById(envelope.eventId())) {
            log.debug("Skipping already-processed event {}", envelope.eventId());
            return;
        }
        try {
            String payloadJson = objectMapper.writeValueAsString(envelope.payload());
            auditLogRepository.save(new AuditLog(
                    envelope.eventId(),
                    envelope.eventType(),
                    envelope.aggregateType(),
                    envelope.aggregateId(),
                    envelope.occurredAt(),
                    payloadJson));
            processedEventRepository.save(new ProcessedEvent(envelope.eventId()));
        } catch (DataIntegrityViolationException e) {
            log.debug("Event {} already persisted concurrently, ignoring", envelope.eventId());
            return;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize audit payload for " + envelope.eventId(), e);
        }
        log.info("AUDIT persisted event_type={} entity_type={} entity_id={} event_id={}",
                envelope.eventType(), envelope.aggregateType(), envelope.aggregateId(), envelope.eventId());
    }
}