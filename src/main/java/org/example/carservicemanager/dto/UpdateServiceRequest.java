package org.example.carservicemanager.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.carservicemanager.enums.ServiceStatus;

public record UpdateServiceRequest(
        @Size(max = 120) String title,
        @Size(max = 5000) String description,
        ServiceStatus status,
        @NotNull Long version
) {}