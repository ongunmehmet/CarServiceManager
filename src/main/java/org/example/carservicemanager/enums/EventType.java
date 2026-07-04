package org.example.carservicemanager.enums;

public enum EventType {
    CAR_CREATED(EntityType.CAR, "CarCreated"),
    CAR_UPDATED(EntityType.CAR, "CarUpdated"),
    SERVICE_CREATED(EntityType.SERVICE, "ServiceCreated"),
    SERVICE_UPDATED(EntityType.SERVICE, "ServiceUpdated");

    private final EntityType entityType;
    private final String wireName;

    EventType(EntityType entityType, String wireName) {
        this.entityType = entityType;
        this.wireName = wireName;
    }

    public EntityType aggregateType() {
        return entityType;
    }

    public String wireName() {
        return wireName;
    }
}
