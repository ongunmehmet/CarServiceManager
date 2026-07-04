package org.example.carservicemanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CarServiceManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CarServiceManagerApplication.class, args);
    }

}
