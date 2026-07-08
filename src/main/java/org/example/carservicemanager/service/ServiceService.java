package org.example.carservicemanager.service;

import org.example.carservicemanager.dto.CreateServiceRequest;
import org.example.carservicemanager.dto.ServiceEventPayload;
import org.example.carservicemanager.dto.ServiceResponse;
import org.example.carservicemanager.dto.UpdateServiceRequest;
import org.example.carservicemanager.entity.Car;
import org.example.carservicemanager.entity.ServiceEntity;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.enums.ServiceStatus;
import org.example.carservicemanager.error.BusinessRuleViolationException;
import org.example.carservicemanager.error.ResourceNotFoundException;
import org.example.carservicemanager.error.StaleUpdateException;
import org.example.carservicemanager.outbox.OutboxWriter;
import org.example.carservicemanager.repository.CarRepository;
import org.example.carservicemanager.repository.ServiceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ServiceService {

    private static final Logger log = LoggerFactory.getLogger(ServiceService.class);

    static final int MAX_ACTIVE_PER_CAR = 2;

    private final ServiceRepository serviceRepository;
    private final CarRepository carRepository;
    private final StatusTransitionPolicy transitionPolicy;
    private final OutboxWriter outboxWriter;

    public ServiceService(ServiceRepository serviceRepository,
                          CarRepository carRepository,
                          StatusTransitionPolicy transitionPolicy,
                          OutboxWriter outboxWriter) {
        this.serviceRepository = serviceRepository;
        this.carRepository = carRepository;
        this.transitionPolicy = transitionPolicy;
        this.outboxWriter = outboxWriter;
    }

    @Transactional(readOnly = true)
    public Page<ServiceResponse> list(Long carId, ServiceStatus status, String title, Pageable pageable) {

        String titleFilter = (title == null || title.isBlank()) ? null : title.trim();
        return serviceRepository.search(carId, status, titleFilter, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ServiceResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ServiceResponse create(CreateServiceRequest request) {
        Car car = carRepository.findById(request.carId())
                .orElseThrow(() -> new ResourceNotFoundException("Car", request.carId()));
        ServiceEntity service = new ServiceEntity(request.title().trim(), trimToNull(request.description()), car);
        service = serviceRepository.saveAndFlush(service);
        outboxWriter.append(EventType.SERVICE_CREATED, service.getId(), ServiceEventPayload.from(service));
        log.info("Service created: id={} carId={} status={}", service.getId(), car.getId(), service.getStatus());
        return toResponse(service);
    }

    @Transactional
    public ServiceResponse update(Long id, UpdateServiceRequest request) {
        ServiceEntity service = findOrThrow(id);

        if (!service.getVersion().equals(request.version())) {
            throw new StaleUpdateException(service.getVersion());
        }

        ServiceStatus previousStatus = service.getStatus();
        boolean changed = false;

        if (request.title() != null || request.description() != null) {
            service.updateDetails(
                    request.title() == null ? null : request.title().trim(),
                    request.description() == null ? null : request.description().trim());
            changed = true;
        }

        if (request.status() != null && request.status() != service.getStatus()) {
            applyTransition(service, request.status());
            changed = true;
        }

        if (changed) {
            service = serviceRepository.saveAndFlush(service);
            outboxWriter.append(EventType.SERVICE_UPDATED, service.getId(), ServiceEventPayload.from(service));
            if (service.getStatus() != previousStatus) {
                log.info("Service {} status {} -> {}", service.getId(), previousStatus, service.getStatus());
            } else {
                log.info("Service {} details updated", service.getId());
            }
        }
        return toResponse(service);
    }

    private void applyTransition(ServiceEntity service, ServiceStatus target) {
        transitionPolicy.assertCanTransition(service.getStatus(), target);

        if (target == ServiceStatus.IN_PROGRESS) {
            Long carId = service.getCar().getId();

            carRepository.lockById(carId)
                    .orElseThrow(() -> new ResourceNotFoundException("Car", carId));
            long active = serviceRepository.countByCar_IdAndStatus(carId, ServiceStatus.IN_PROGRESS);
            if (active >= MAX_ACTIVE_PER_CAR) {
                throw new BusinessRuleViolationException(
                        "MAX_ACTIVE_SERVICES",
                        "Car " + carId + " already has " + MAX_ACTIVE_PER_CAR
                                + " services IN_PROGRESS. Complete one before starting another.");
            }
        }
        service.changeStatus(target);
    }

    private ServiceEntity findOrThrow(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service", id));
    }

    private ServiceResponse toResponse(ServiceEntity s) {
        List<ServiceStatus> next = new ArrayList<>(transitionPolicy.nextAllowed(s.getStatus()));
        return ServiceResponse.from(s, next);
    }

    private static String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}