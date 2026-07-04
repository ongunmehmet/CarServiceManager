package org.example.carservicemanager.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = LicensePlateValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidLicensePlate {
    String message() default "Invalid license plate format. Expected 2-8 alphanumeric characters optionally separated by '-' or space (e.g. 34ABC123, ABC-1234).";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}