package org.example.carservicemanager.repository;

import org.example.carservicemanager.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    boolean existsByEventId(String eventId);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:entityType IS NULL OR a.entityType = :entityType)
              AND (:entityId   IS NULL OR a.entityId   = :entityId)
            """)
    Page<AuditLog> search(@Param("entityType") String entityType,
                          @Param("entityId") Long entityId,
                          Pageable pageable);
}

