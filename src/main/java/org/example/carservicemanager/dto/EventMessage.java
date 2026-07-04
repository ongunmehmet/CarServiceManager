package org.example.carservicemanager.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record EventMessage(
        String eventId,
        String aggregateType,
        Long aggregateId,
        String eventType,
        Instant occurredAt,
        JsonNode payload
) {}

