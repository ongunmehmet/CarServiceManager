package org.example.carservicemanager.dto;

import org.example.carservicemanager.entity.Car;

public record CarEventPayload(Long id, String licensePlate, String brand, String model) {

    public static CarEventPayload from(Car car) {
        return new CarEventPayload(car.getId(), car.getLicensePlate(), car.getBrand(), car.getModel());
    }
}
