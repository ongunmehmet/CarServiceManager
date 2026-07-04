package org.example.carservicemanager.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.carservicemanager.entity.OutboxEvent;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.repository.OutboxRepository;
import org.springframework.stereotype.Component;

@Component
public class OutboxWriter {

    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxWriter(OutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void append(EventType eventType, Long aggregateId, Object payload) {
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox payload for " + eventType, e);
        }
        repository.save(new OutboxEvent(
                eventType.aggregateType().wireName(), aggregateId, eventType.wireName(), json));
    }
}