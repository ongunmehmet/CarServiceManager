package org.example.carservicemanager.messaging;

import org.example.carservicemanager.entity.OutboxEvent;
import org.example.carservicemanager.outbox.OutboxProcessor;
import org.example.carservicemanager.repository.OutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxPublisher {

    private final OutboxRepository outboxRepository;
    private final OutboxProcessor processor;
    private final int batchSize;

    public OutboxPublisher(OutboxRepository outboxRepository,
                           OutboxProcessor processor,
                           @Value("${outbox.batch-size:50}") Integer batchSize) {
        this.outboxRepository = outboxRepository;
        this.processor = processor;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:500}")
    public void publishPending() {
        List<OutboxEvent> batch = outboxRepository.findPending(
                OutboxEvent.Status.PENDING, PageRequest.of(0, batchSize));
        for (OutboxEvent event : batch) {
            processor.process(event.getId());
        }
    }
}