package org.example.carservicemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


import java.lang.reflect.Field;
import java.util.Optional;

import org.example.carservicemanager.dto.CarResponse;
import org.example.carservicemanager.dto.CreateCarRequest;
import org.example.carservicemanager.dto.UpdateCarRequest;
import org.example.carservicemanager.entity.Car;
import org.example.carservicemanager.enums.EventType;
import org.example.carservicemanager.error.DuplicateLicensePlateException;
import org.example.carservicemanager.error.ResourceNotFoundException;
import org.example.carservicemanager.outbox.OutboxWriter;
import org.example.carservicemanager.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;


@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;
    @Mock
    private OutboxWriter outboxWriter;

    @InjectMocks private CarService carService;


    @Test
    void create_normalizesPlate_persists_andWritesCreatedEvent() {
        // Lower-case + surrounding spaces on the way in...
        var request = new CreateCarRequest("  34abc34 ", "Toyota", "Corolla");
        when(carRepository.existsByLicensePlate("34ABC34")).thenReturn(false); // ...checked upper-cased
        when(carRepository.saveAndFlush(any(Car.class))).thenAnswer(inv -> {
            Car c = inv.getArgument(0);
            setField(c, "id", 7L);
            return c;
        });

        CarResponse response = carService.create(request);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.licensePlate()).isEqualTo("34ABC34"); // stored normalized
        verify(outboxWriter).append(eq(EventType.CAR_CREATED), eq(7L), any());
    }

    @Test
    void create_whenPlateExists_throwsConflict_andWritesNothing() {
        var request = new CreateCarRequest("34ABC34", "Toyota", "Corolla");
        when(carRepository.existsByLicensePlate("34ABC34")).thenReturn(true);

        assertThatThrownBy(() -> carService.create(request))
                .isInstanceOf(DuplicateLicensePlateException.class);

        verify(carRepository, never()).saveAndFlush(any());
        verify(outboxWriter, never()).append(any(), any(), any());
    }

    @Test
    void create_whenUniqueIndexRejectsUnderRace_throwsConflict_andWritesNothing() {
        var request = new CreateCarRequest("34ABC34", "Toyota", "Corolla");
        // Pre-check passes, but a concurrent insert wins and the DB unique index rejects ours.
        when(carRepository.existsByLicensePlate("34ABC34")).thenReturn(false);
        when(carRepository.saveAndFlush(any(Car.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> carService.create(request))
                .isInstanceOf(DuplicateLicensePlateException.class);

        verify(outboxWriter, never()).append(any(), any(), any());
    }


    @Test
    void update_whenCarMissing_throwsNotFound() {
        when(carRepository.findById(99L)).thenReturn(Optional.empty());
        var request = new UpdateCarRequest("34ABC34", "Toyota", "Corolla");

        assertThatThrownBy(() -> carService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(outboxWriter, never()).append(any(), any(), any());
    }

    @Test
    void update_changingToFreePlate_succeeds_andWritesUpdatedEvent() {
        Car existing = new Car("34ABC34", "Toyota", "Corolla");
        setField(existing, "id", 5L);
        when(carRepository.findById(5L)).thenReturn(Optional.of(existing));
        // New plate differs from current, so uniqueness is checked -> free.
        when(carRepository.existsByLicensePlate("35XYZ35")).thenReturn(false);
        when(carRepository.saveAndFlush(existing)).thenReturn(existing);

        var request = new UpdateCarRequest("35XYZ35", "Toyota", "Corolla Hybrid");
        CarResponse response = carService.update(5L, request);

        assertThat(response.licensePlate()).isEqualTo("35XYZ35");
        assertThat(response.model()).isEqualTo("Corolla Hybrid");
        verify(outboxWriter).append(eq(EventType.CAR_UPDATED), eq(5L), any());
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

