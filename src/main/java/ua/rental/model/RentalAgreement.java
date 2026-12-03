package ua.rental.model;

import ua.rental.util.RentalUtils;
import java.time.LocalDate;
import java.util.Comparator;

public record RentalAgreement(
        SportsCustomer customer,
        EquipmentItem item,
        LocalDate rentStartDate,
        LocalDate rentEndDate,
        double depositPaid
) implements Comparable<RentalAgreement> {
    private static final Comparator<RentalAgreement> NATURAL_ORDER =
            Comparator.comparing(RentalAgreement::customer)
                    .thenComparing(RentalAgreement::item)
                    .thenComparing(RentalAgreement::rentStartDate)
                    .thenComparing(RentalAgreement::rentEndDate)
                    .thenComparingDouble(RentalAgreement::depositPaid);

    public RentalAgreement {
        RentalUtils.requireNonNull(customer, "customer");
        RentalUtils.requireNonNull(item, "item");
        RentalUtils.requireNonNull(rentStartDate, "rentStartDate");
        RentalUtils.requireNonNull(rentEndDate, "rentEndDate");
        RentalUtils.requireNonNegative(depositPaid, "depositPaid");

        if (rentEndDate.isBefore(rentStartDate)) {
            throw new IllegalArgumentException("Rental end date (" + rentEndDate + ") cannot be before start date (" + rentStartDate + ")");
        }
    }
    @Override
    public int compareTo(RentalAgreement other) {
        return NATURAL_ORDER.compare(this, other);
    }
}
