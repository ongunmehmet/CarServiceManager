package org.example.carservicemanager.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.example.carservicemanager.entity.OutboxEvent;
import org.example.carservicemanager.repository.OutboxRepository;
import org.springframework.stereotype.Component;


@Component
public class OutboxMetrics {

    public OutboxMetrics(MeterRegistry registry, OutboxRepository repository) {
        Gauge.builder("outbox.events.pending", () -> repository.countByStatus(OutboxEvent.Status.PENDING))
                .description("Outbox events awaiting publication")
                .register(registry);
        Gauge.builder("outbox.events.failed", () -> repository.countByStatus(OutboxEvent.Status.FAILED))
                .description("Outbox events parked as terminally failed")
                .register(registry);
    }
}