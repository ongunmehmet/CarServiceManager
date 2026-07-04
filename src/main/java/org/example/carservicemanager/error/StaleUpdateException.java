package org.example.carservicemanager.error;

public class StaleUpdateException extends RuntimeException {

    private final Long currentVersion;

    public StaleUpdateException(Long currentVersion) {
        super("The record has been modified by another user. Please refresh and retry.");
        this.currentVersion = currentVersion;
    }

    public Long getCurrentVersion() { return currentVersion; }
}