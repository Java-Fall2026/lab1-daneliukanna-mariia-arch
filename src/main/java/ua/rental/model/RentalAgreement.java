package ua.rental.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ua.rental.validation.ValidRentalPeriod;
import java.util.Comparator;
import java.time.LocalDate;

@ValidRentalPeriod
public record RentalAgreement(
 @NotNull(message="Клієнта потрібно вказати") @Valid SportsCustomer customer,
 @NotNull(message="Обладнання потрібно вказати") @Valid EquipmentItem item,
 @NotNull(message="Дату початку оренди потрібно вказати") @FutureOrPresent(message="Дата початку оренди не може бути в минулому") LocalDate rentStartDate,
 @NotNull(message="Дату завершення оренди потрібно вказати") LocalDate rentEndDate,
 @PositiveOrZero(message="Депозит не може бути від'ємним") @Max(value=1000000,message="Депозит не може перевищувати 1000000") double depositPaid
) implements Comparable<RentalAgreement> {
 private static final Comparator<RentalAgreement> NATURAL_ORDER=Comparator.comparing(RentalAgreement::customer)
  .thenComparing(RentalAgreement::item).thenComparing(RentalAgreement::rentStartDate)
  .thenComparing(RentalAgreement::rentEndDate).thenComparingDouble(RentalAgreement::depositPaid);
 @Override public int compareTo(RentalAgreement other){return NATURAL_ORDER.compare(this,other);}
}
