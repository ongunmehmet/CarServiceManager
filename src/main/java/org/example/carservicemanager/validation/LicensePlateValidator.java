package org.example.carservicemanager.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class LicensePlateValidator implements ConstraintValidator<ValidLicensePlate, String> {

    private static final Pattern PATTERN = Pattern.compile(
            "^(0[1-9]|[1-7][0-9]|8[01])\\s?[A-Z]{1,3}\\s?[0-9]{2,5}$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return false;
        return PATTERN.matcher(value.trim()).matches();
    }
}

