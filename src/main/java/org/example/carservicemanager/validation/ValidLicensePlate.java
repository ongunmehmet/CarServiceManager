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
    String message() default "Invalid Turkish license plate. Expected: province code 01-81, 1-3 letters, 2-5 digits (e.g. 34 ABC 123, 06A1234).";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}