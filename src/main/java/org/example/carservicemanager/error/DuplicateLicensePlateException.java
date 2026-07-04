package org.example.carservicemanager.error;

public class DuplicateLicensePlateException extends RuntimeException {

    private final String licensePlate;

    public DuplicateLicensePlateException(String licensePlate) {
        super("A car with license plate '" + licensePlate + "' already exists");
        this.licensePlate = licensePlate;
    }

    public String getLicensePlate() { return licensePlate; }
}

