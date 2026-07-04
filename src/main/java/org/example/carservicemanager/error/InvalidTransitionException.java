package org.example.carservicemanager.error;

import org.example.carservicemanager.enums.ServiceStatus;

public class InvalidTransitionException extends RuntimeException {

    private final ServiceStatus from;
    private final ServiceStatus to;

    public InvalidTransitionException(ServiceStatus from, ServiceStatus to) {
        super("Cannot transition from " + from + " to " + to
                + ": only PENDING→IN_PROGRESS→DONE forward transitions are allowed");
        this.from = from;
        this.to = to;
    }

    public ServiceStatus getFrom() { return from; }
    public ServiceStatus getTo() { return to; }
}

