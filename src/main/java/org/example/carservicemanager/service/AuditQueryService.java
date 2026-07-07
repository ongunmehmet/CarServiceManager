package org.example.carservicemanager.service;

import org.example.carservicemanager.dto.AuditLogResponse;
import org.example.carservicemanager.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class AuditQueryService {

    private final AuditLogRepository auditLogRepository;

    public AuditQueryService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> list(String entityType, Long entityId, Pageable pageable) {
        return auditLogRepository.search(entityType, entityId, pageable).map(AuditLogResponse::from);
    }
}