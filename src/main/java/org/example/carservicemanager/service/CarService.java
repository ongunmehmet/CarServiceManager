package org.example.carservicemanager.service;

import org.example.carservicemanager.dto.CarEventPayload;
import org.example.carservicemanager.dto.CarResponse;
import org.example.carservicemanager.dto.CreateCarRequest;
import org.example.carservicemanager.dto.UpdateCarRequest;
import org.example.carservicemanager.entity.Car;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.error.DuplicateLicensePlateException;
import org.example.carservicemanager.error.ResourceNotFoundException;
import org.example.carservicemanager.outbox.OutboxWriter;
import org.example.carservicemanager.repository.CarRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarService {

    private static final Logger log = LoggerFactory.getLogger(CarService.class);

    private final CarRepository carRepository;
    private final OutboxWriter outboxWriter;

    public CarService(CarRepository carRepository, OutboxWriter outboxWriter) {
        this.carRepository = carRepository;
        this.outboxWriter = outboxWriter;
    }

    @Transactional(readOnly = true)
    public Page<CarResponse> list(Pageable pageable) {
        return carRepository.findAll(pageable).map(CarResponse::from);
    }

    @Transactional(readOnly = true)
    public CarResponse getById(Long id) {
        return CarResponse.from(findOrThrow(id));
    }

    @Transactional
    public CarResponse create(CreateCarRequest request) {
        String plate = normalizePlate(request.licensePlate());

        if (carRepository.existsByLicensePlate(plate)) {
            throw new DuplicateLicensePlateException(plate);
        }
        Car car = new Car(plate, request.brand().trim(), request.model().trim());
        try {
            car = carRepository.saveAndFlush(car);
        } catch (DataIntegrityViolationException e) {

            throw new DuplicateLicensePlateException(plate);
        }
        outboxWriter.append(EventType.CAR_CREATED, car.getId(), CarEventPayload.from(car));
        log.info("Car created: id={} plate={}", car.getId(), car.getLicensePlate());
        return CarResponse.from(car);
    }

    @Transactional
    public CarResponse update(Long id, UpdateCarRequest request) {
        Car car = findOrThrow(id);
        String plate = normalizePlate(request.licensePlate());
        if (!plate.equals(car.getLicensePlate()) && carRepository.existsByLicensePlate(plate)) {
            throw new DuplicateLicensePlateException(plate);
        }
        car.update(plate, request.brand().trim(), request.model().trim());
        try {
            car = carRepository.saveAndFlush(car);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateLicensePlateException(plate);
        }
        outboxWriter.append(EventType.CAR_UPDATED, car.getId(), CarEventPayload.from(car));
        log.info("Car updated: id={} plate={}", car.getId(), car.getLicensePlate());
        return CarResponse.from(car);
    }

    private Car findOrThrow(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Car", id));
    }


    private static String normalizePlate(String raw) {
        return raw == null ? null : raw.trim().toUpperCase();
    }
}

