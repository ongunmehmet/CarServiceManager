package org.example.carservicemanager.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class LicensePlateValidator implements ConstraintValidator<ValidLicensePlate, String> {

    private static final Pattern PATTERN =
            Pattern.compile("^[A-Za-z0-9]{1,4}([- ]?[A-Za-z0-9]{1,4}){1,3}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 4 || trimmed.length() > 14) return false;
        return PATTERN.matcher(trimmed).matches();
    }
}

