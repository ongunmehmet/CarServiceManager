package org.example.carservicemanager.enums;

public enum EntityType {
    CAR("Car"),
    SERVICE("Service");

    private final String wireName;

    EntityType(String wireName) {
        this.wireName = wireName;
    }

    public String wireName() {
        return wireName;
    }
}

