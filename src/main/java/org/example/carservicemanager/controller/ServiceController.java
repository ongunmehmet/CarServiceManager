package org.example.carservicemanager.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.example.carservicemanager.dto.CreateServiceRequest;
import org.example.carservicemanager.dto.PagedResponse;
import org.example.carservicemanager.dto.ServiceResponse;
import org.example.carservicemanager.dto.UpdateServiceRequest;
import org.example.carservicemanager.enums.ServiceStatus;
import org.example.carservicemanager.service.ServiceService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceService serviceService;

    public ServiceController(ServiceService serviceService) {
        this.serviceService = serviceService;
    }

    @GetMapping
    public PagedResponse<ServiceResponse> list(
            @RequestParam(required = false) @Positive(message = "carId pozitif olmalı") Long carId,
            @RequestParam(required = false) ServiceStatus status,
            @RequestParam(required = false) String title,
            Pageable pageable) {
        return PagedResponse.from(serviceService.list(carId, status, title, pageable));
    }

    @GetMapping("/{id}")
    public ServiceResponse getById(@PathVariable @Positive(message = "id pozitif olmalı") Long id) {
        return serviceService.getById(id);
    }

    @PostMapping
    public ResponseEntity<ServiceResponse> create(@Valid @RequestBody CreateServiceRequest request,
                                                  UriComponentsBuilder uriBuilder) {
        ServiceResponse created = serviceService.create(request);

        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ServiceResponse update(@PathVariable @Positive(message = "id pozitif olmalı") Long id,
                                  @Valid @RequestBody UpdateServiceRequest request) {
        return serviceService.update(id, request);
    }
}