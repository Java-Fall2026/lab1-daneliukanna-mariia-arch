package ua.rental.model;

import ua.rental.util.RentalUtils;

import java.util.Comparator;

public record SportsCustomer(String passportNumber, String fullName, String phone) implements Comparable<SportsCustomer> {
    private static final Comparator<SportsCustomer> NATURAL_ORDER =
            Comparator.comparing(SportsCustomer::passportNumber)
                    .thenComparing(SportsCustomer::fullName)
                    .thenComparing(SportsCustomer::phone);

    public SportsCustomer {
        RentalUtils.requireNonBlank(passportNumber, "passportNumber");
        RentalUtils.requireNonBlank(fullName, "fullName");
        RentalUtils.requireNonBlank(phone, "phone");
    }

    @Override
    public int compareTo(SportsCustomer other) {
        return NATURAL_ORDER.compare(this, other);
    }

    public static SportsCustomer of(String passportNumber, String fullName, String phone) {
        return new SportsCustomer(passportNumber, fullName, phone);
    }
}
