package org.example.carservicemanager.outbox;


import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;

import org.example.carservicemanager.dto.CarResponse;
import org.example.carservicemanager.dto.CreateCarRequest;
import org.example.carservicemanager.entity.AuditLog;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.repository.AuditLogRepository;
import org.example.carservicemanager.service.CarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OutboxAudit extends AbstractIntegrationTest {

    @Autowired
    CarService carService;
    @Autowired
    AuditLogRepository auditLogRepository;

    @Test
    void creatingCar_eventuallyProducesAuditLog() {
        CarResponse car = carService.create(new CreateCarRequest("34AUD777", "Audi", "A3"));

        await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(250)).untilAsserted(() -> {
            List<AuditLog> logs = auditLogRepository.findAll().stream()
                    .filter(l -> "Car".equals(l.getEntityType()) && car.id().equals(l.getEntityId()))
                    .toList();
            assertThat(logs).isNotEmpty();
            assertThat(logs.get(0).getEventType()).isEqualTo(EventType.CAR_CREATED.wireName());
            assertThat(logs.get(0).getPayload()).contains("34AUD777");
        });
    }
}