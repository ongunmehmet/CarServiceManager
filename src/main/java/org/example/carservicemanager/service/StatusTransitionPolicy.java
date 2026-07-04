package org.example.carservicemanager.service;

import org.example.carservicemanager.enums.ServiceStatus;
import org.example.carservicemanager.error.InvalidTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public final class StatusTransitionPolicy {

    private static final Map<ServiceStatus, Set<ServiceStatus>> ALLOWED = Map.of(
            ServiceStatus.PENDING,     EnumSet.of(ServiceStatus.IN_PROGRESS),
            ServiceStatus.IN_PROGRESS, EnumSet.of(ServiceStatus.DONE),
            ServiceStatus.DONE,        EnumSet.noneOf(ServiceStatus.class)
    );

    public void assertCanTransition(ServiceStatus from, ServiceStatus to) {
        if (from == to || !ALLOWED.get(from).contains(to)) {
            throw new InvalidTransitionException(from, to);
        }
    }

    public Set<ServiceStatus> nextAllowed(ServiceStatus from) {
        return ALLOWED.getOrDefault(from, EnumSet.noneOf(ServiceStatus.class));
    }
}