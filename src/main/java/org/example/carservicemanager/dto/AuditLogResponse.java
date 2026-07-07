package org.example.carservicemanager.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import org.example.carservicemanager.entity.AuditLog;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String eventType,
        String entityType,
        Long entityId,
        Instant occurredAt,
        @JsonRawValue String payload
) {
    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(
                a.getId(),
                a.getEventType(),
                a.getEntityType(),
                a.getEntityId(),
                a.getOccurredAt(),
                a.getPayload());
    }
}