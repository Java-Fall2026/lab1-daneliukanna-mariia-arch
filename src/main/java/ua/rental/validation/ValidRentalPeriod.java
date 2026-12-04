package ua.rental.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = RentalPeriodValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidRentalPeriod {
    String message() default "Дата завершення оренди має бути пізніше дати початку";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
