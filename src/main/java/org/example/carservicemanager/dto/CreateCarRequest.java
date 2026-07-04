package org.example.carservicemanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.example.carservicemanager.validation.ValidLicensePlate;

public record CreateCarRequest(
        @ValidLicensePlate String licensePlate,
        @NotBlank @Size(max = 64) String brand,
        @NotBlank @Size(max = 64) String model
) {}
