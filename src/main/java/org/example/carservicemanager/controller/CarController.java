package org.example.carservicemanager.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.example.carservicemanager.dto.CarResponse;
import org.example.carservicemanager.dto.CreateCarRequest;
import org.example.carservicemanager.dto.PagedResponse;
import org.example.carservicemanager.dto.UpdateCarRequest;
import org.example.carservicemanager.service.CarService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/cars")
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping
    public PagedResponse<CarResponse> list(Pageable pageable) {
        return PagedResponse.from(carService.list(pageable));
    }

    @GetMapping("/{id}")
    public CarResponse getById(@PathVariable @Positive(message = "id pozitif olmalı") Long id) {
        return carService.getById(id);
    }

    @PostMapping
    public ResponseEntity<CarResponse> create(@Valid @RequestBody CreateCarRequest request,
                                              UriComponentsBuilder uriBuilder) {
        CarResponse created = carService.create(request);

        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CarResponse update(@PathVariable @Positive(message = "id pozitif olmalı") Long id,
                              @Valid @RequestBody UpdateCarRequest request) {
        return carService.update(id, request);
    }
}