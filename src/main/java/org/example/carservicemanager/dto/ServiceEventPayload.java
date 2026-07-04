package org.example.carservicemanager.dto;

import org.example.carservicemanager.entity.ServiceEntity;
import org.example.carservicemanager.enums.ServiceStatus;

public record ServiceEventPayload(
        Long id,
        String title,
        String description,
        ServiceStatus status,
        Long carId,
        String carLicensePlate
) {
    public static ServiceEventPayload from(ServiceEntity s) {
        return new ServiceEventPayload(
                s.getId(),
                s.getTitle(),
                s.getDescription(),
                s.getStatus(),
                s.getCar().getId(),
                s.getCar().getLicensePlate()
        );
    }
}