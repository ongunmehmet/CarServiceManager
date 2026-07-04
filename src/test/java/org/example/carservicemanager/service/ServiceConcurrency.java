package org.example.carservicemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.example.carservicemanager.dto.CarResponse;
import org.example.carservicemanager.dto.CreateCarRequest;
import org.example.carservicemanager.dto.CreateServiceRequest;
import org.example.carservicemanager.dto.UpdateServiceRequest;
import org.example.carservicemanager.enums.ServiceStatus;
import org.example.carservicemanager.error.BusinessRuleViolationException;
import org.example.carservicemanager.error.StaleUpdateException;
import org.example.carservicemanager.outbox.AbstractIntegrationTest;
import org.example.carservicemanager.repository.ServiceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

class ServiceConcurrency extends AbstractIntegrationTest {

    @Autowired
    CarService carService;
    @Autowired
    ServiceService serviceService;
    @Autowired
    ServiceRepository serviceRepository;

    private static final AtomicInteger PLATE_SEQ = new AtomicInteger();

    private CarResponse newCar() {
        int n = PLATE_SEQ.incrementAndGet();
        return carService.create(new CreateCarRequest("34ABC" + (100 + n), "Toyota", "Corolla"));
    }

    @Test
    void staleUpdate_isRejectedDeterministically() {
        CarResponse car = newCar();
        Long id = serviceService.create(new CreateServiceRequest("Oil change", "d", car.id())).id();

        serviceService.update(id, new UpdateServiceRequest("First edit", null, null, 0L));

        assertThatThrownBy(() -> serviceService.update(id, new UpdateServiceRequest("Second edit", null, null, 0L)))
                .isInstanceOf(StaleUpdateException.class);
    }

    @Test
    void concurrentUpdates_onlyOneWins() throws Exception {
        CarResponse car = newCar();
        Long id = serviceService.create(new CreateServiceRequest("Inspection", "d", car.id())).id();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<String> attempt = () -> {
            start.await();
            try {
                serviceService.update(id, new UpdateServiceRequest("edit", null, null, 0L));
                return "OK";
            } catch (StaleUpdateException | ObjectOptimisticLockingFailureException e) {
                return "CONFLICT";
            }
        };
        Future<String> a = pool.submit(attempt);
        Future<String> b = pool.submit(attempt);
        start.countDown();
        List<String> results = List.of(a.get(), b.get());
        pool.shutdown();

        assertThat(results).containsExactlyInAnyOrder("OK", "CONFLICT");
    }

    @Test
    void maxTwoInProgress_neverSlipsToThree_underConcurrency() throws Exception {
        CarResponse car = newCar();
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ids.add(serviceService.create(new CreateServiceRequest("S" + i, "d", car.id())).id());
        }

        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (Long id : ids) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    serviceService.update(id, new UpdateServiceRequest(null, null, ServiceStatus.IN_PROGRESS, 0L));
                    return true;
                } catch (BusinessRuleViolationException e) {
                    return false;
                }
            }));
        }
        start.countDown();

        long succeeded = 0;
        for (Future<Boolean> f : futures) {
            if (f.get()) succeeded++;
        }
        pool.shutdown();

        assertThat(succeeded).isEqualTo(2);
        assertThat(serviceRepository.countByCar_IdAndStatus(car.id(), ServiceStatus.IN_PROGRESS)).isEqualTo(2);
    }
}