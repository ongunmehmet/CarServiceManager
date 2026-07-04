package org.example.carservicemanager.service;

import org.example.carservicemanager.dto.CreateServiceRequest;
import org.example.carservicemanager.dto.ServiceResponse;
import org.example.carservicemanager.dto.UpdateServiceRequest;
import org.example.carservicemanager.entity.Car;
import org.example.carservicemanager.entity.ServiceEntity;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.enums.ServiceStatus;
import org.example.carservicemanager.error.BusinessRuleViolationException;
import org.example.carservicemanager.error.ResourceNotFoundException;
import org.example.carservicemanager.error.StaleUpdateException;
import org.example.carservicemanager.outbox.OutboxWriter;
import org.example.carservicemanager.repository.CarRepository;
import org.example.carservicemanager.repository.ServiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceServiceTest {

    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private CarRepository carRepository;
    @Mock
    private StatusTransitionPolicy transitionPolicy;
    @Mock
    private OutboxWriter outboxWriter;

    @InjectMocks
    private ServiceService serviceService;

    private Car car;

    @BeforeEach
    void setUp() {
        car = new Car("34ABC34", "Toyota", "Corolla");
        setField(car, "id", 5L);
    }


    @Test
    void create_persistsService_andWritesCreatedEvent() {
        var request = new CreateServiceRequest("Oil change", "Full synthetic", 5L);
        when(carRepository.findById(5L)).thenReturn(Optional.of(car));
        when(serviceRepository.saveAndFlush(any(ServiceEntity.class)))
                .thenAnswer(inv -> { // simulate JPA assigning the id on flush
                    ServiceEntity s = inv.getArgument(0);
                    setField(s, "id", 10L);
                    setField(s, "version", 0L);
                    return s;
                });
        when(transitionPolicy.nextAllowed(ServiceStatus.PENDING))
                .thenReturn( Set.of(ServiceStatus.IN_PROGRESS));

        ServiceResponse response = serviceService.create(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(ServiceStatus.PENDING);

        // The outbox row is written in the same call, tagged as SERVICE_CREATED for the new id.
        ArgumentCaptor<EventType> type = ArgumentCaptor.forClass(EventType.class);
        verify(outboxWriter).append(type.capture(), eq(10L), any());
        assertThat(type.getValue()).isEqualTo(EventType.SERVICE_CREATED);
    }

    @Test
    void create_whenCarMissing_throwsNotFound_andWritesNothing() {
        var request = new CreateServiceRequest("Oil change", null, 99L);
        when(carRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(serviceRepository, never()).saveAndFlush(any());
        verify(outboxWriter, never()).append(any(), any(), any());
    }


    @Test
    void update_withStaleVersion_throwsConflict_andWritesNothing() {
        ServiceEntity service = existingService(ServiceStatus.PENDING, /*version*/ 3L);
        when(serviceRepository.findById(10L)).thenReturn(Optional.of(service));

        // Client still holds version 2, but the row has moved on to 3 -> clean 409.
        var request = new UpdateServiceRequest("new title", null, null, 2L);

        assertThatThrownBy(() -> serviceService.update(10L, request))
                .isInstanceOf(StaleUpdateException.class);

        verify(serviceRepository, never()).saveAndFlush(any());
        verify(outboxWriter, never()).append(any(), any(), any());
    }


    @Test
    void update_advancingToInProgress_underLimit_succeeds_andWritesUpdatedEvent() {
        ServiceEntity service = existingService(ServiceStatus.PENDING, 0L);
        when(serviceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(serviceRepository.saveAndFlush(service)).thenReturn(service);

        when(carRepository.lockById(5L)).thenReturn(Optional.of(car));
        when(serviceRepository.countByCar_IdAndStatus(5L, ServiceStatus.IN_PROGRESS)).thenReturn(1L);
        when(transitionPolicy.nextAllowed(ServiceStatus.IN_PROGRESS))
                .thenReturn(Set.of(ServiceStatus.DONE));

        var request = new UpdateServiceRequest(null, null, ServiceStatus.IN_PROGRESS, 0L);
        ServiceResponse response = serviceService.update(10L, request);

        assertThat(response.status()).isEqualTo(ServiceStatus.IN_PROGRESS);

        verify(transitionPolicy).assertCanTransition(ServiceStatus.PENDING, ServiceStatus.IN_PROGRESS);
        verify(outboxWriter).append(eq(EventType.SERVICE_UPDATED), eq(10L), any());
    }

    @Test
    void update_advancingToInProgress_atLimit_throwsBusinessRule_andWritesNothing() {
        ServiceEntity service = existingService(ServiceStatus.PENDING, 0L);
        when(serviceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(carRepository.lockById(5L)).thenReturn(Optional.of(car));
        // Already 2 IN_PROGRESS -> the third must be rejected.
        when(serviceRepository.countByCar_IdAndStatus(5L, ServiceStatus.IN_PROGRESS)).thenReturn(2L);

        var request = new UpdateServiceRequest(null, null, ServiceStatus.IN_PROGRESS, 0L);

        assertThatThrownBy(() -> serviceService.update(10L, request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("IN_PROGRESS");

        verify(serviceRepository, never()).saveAndFlush(any());
        verify(outboxWriter, never()).append(any(), any(), any());
    }


    private ServiceEntity existingService(ServiceStatus status, long version) {
        ServiceEntity service = new ServiceEntity("Oil change", "desc", car);
        service.changeStatus(status);
        setField(service, "id", 10L);
        setField(service, "version", version);
        return service;
    }


    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not set field " + name, e);
        }
    }
}
