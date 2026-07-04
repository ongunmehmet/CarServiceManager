package org.example.carservicemanager.dto;

import org.example.carservicemanager.entity.Car;

import java.time.Instant;

public record CarResponse(
        Long id,
        String licensePlate,
        String brand,
        String model,
        Instant createdAt
) {
    public static CarResponse from(Car car) {
        return new CarResponse(
                car.getId(),
                car.getLicensePlate(),
                car.getBrand(),
                car.getModel(),
                car.getCreatedAt()
        );
    }
}
