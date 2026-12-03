package ua.rental.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.rental.model.RentalAgreement;

public class RentalPeriodValidator implements ConstraintValidator<ValidRentalPeriod, RentalAgreement> {
    @Override
    public boolean isValid(RentalAgreement value, ConstraintValidatorContext context) {
        if (value == null || value.rentStartDate() == null || value.rentEndDate() == null) return true;
        return value.rentEndDate().isAfter(value.rentStartDate());
    }
}
