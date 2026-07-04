package org.example.carservicemanager.repository;

import org.example.carservicemanager.entity.ServiceEntity;
import org.example.carservicemanager.enums.ServiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceRepository extends JpaRepository<ServiceEntity, Long> {

    long countByCar_IdAndStatus(Long carId, ServiceStatus status);


    @Query("""
            SELECT s FROM ServiceEntity s
            WHERE (:carId  IS NULL OR s.car.id = :carId)
              AND (:status IS NULL OR s.status = :status)
              AND (:title  IS NULL OR LOWER(s.title) LIKE LOWER(CONCAT('%', :title, '%')))
            """)
    Page<ServiceEntity> search(@Param("carId") Long carId,
                               @Param("status") ServiceStatus status,
                               @Param("title") String title,
                               Pageable pageable);
}