package org.example.carservicemanager.dto;

import org.example.carservicemanager.entity.ServiceEntity;
import org.example.carservicemanager.enums.ServiceStatus;

import java.time.Instant;
import java.util.List;

public record ServiceResponse(
        Long id,
        String title,
        String description,
        ServiceStatus status,
        Long carId,
        String carLicensePlate,
        Instant createdAt,
        Long version,
        List<ServiceStatus> allowedNextStatuses
) {
    public static ServiceResponse from(ServiceEntity s, List<ServiceStatus> allowedNext) {
        return new ServiceResponse(
                s.getId(),
                s.getTitle(),
                s.getDescription(),
                s.getStatus(),
                s.getCar().getId(),
                s.getCar().getLicensePlate(),
                s.getCreatedAt(),
                s.getVersion(),
                allowedNext
        );
    }
}