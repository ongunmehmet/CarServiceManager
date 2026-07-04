package org.example.carservicemanager.messaging;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.example.carservicemanager.dto.EventMessage;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class RabbitEventPublisher {

    private static final long CONFIRM_TIMEOUT_SECONDS = 5;

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;

    public RabbitEventPublisher(RabbitTemplate rabbitTemplate,
                                @Value("${audit.exchange}") String exchange,
                                @Value("${audit.routing-key}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Retry(name = "outboxPublisher")
    @CircuitBreaker(name = "rabbitPublisher")
    public void publish(EventMessage envelope) {
        CorrelationData correlation = new CorrelationData(envelope.eventId());
        rabbitTemplate.convertAndSend(exchange, routingKey, envelope, correlation);
        try {
            CorrelationData.Confirm confirm =
                    correlation.getFuture().get(CONFIRM_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (confirm == null || !confirm.isAck()) {
                throw new AmqpException("Broker did not ack event " + envelope.eventId()
                        + (confirm == null ? "" : ": " + confirm.getReason()));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Interrupted awaiting publisher confirm for " + envelope.eventId(), e);
        } catch (Exception e) {
            throw new AmqpException("Failed awaiting publisher confirm for " + envelope.eventId(), e);
        }
    }
}