package org.example.carservicemanager.repository;

import org.example.carservicemanager.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    boolean existsByEventId(String eventId);
}

